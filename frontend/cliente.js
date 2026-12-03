// Centralizei aqui todas as chamadas para a API, para não repetir a mesma lógica em cada tela.
// O que essa função faz em toda requisição:
// - coloca o token JWT no cabeçalho Authorization: Bearer <token>
// - quando dá erro, transforma o ErroResposta do back-end (mensagem + lista de campos) num ErroApi
// - se a API responde 401 (token ausente ou expirado), limpa a sessão e avisa o app para voltar ao Login
// Usei fetch puro em vez de axios para não precisar de mais uma dependência.

// Em desenvolvimento uso '/api', que o Vite repassa para o back-end (ver vite.config.js)
const BASE_URL = (import.meta.env.VITE_API_URL || '/api').replace(/\/$/, '')
const CHAVE_SESSAO = 'nip.sessao'

export const EVENTO_SESSAO_EXPIRADA = 'nip:sessao-expirada'

export class ErroApi extends Error {
  constructor(status, mensagem, campos = [], caminho = '') {
    super(mensagem)
    this.name = 'ErroApi'
    this.status = status
    this.campos = campos
    this.caminho = caminho
  }

  // Converte a lista de campos inválidos num objeto { campo: mensagem },
  // para eu mostrar cada erro embaixo do campo certo no formulário.
  // Ex.: { uf: "A UF deve ser...", registroOperadora: "..." }
  get errosPorCampo() {
    return Object.fromEntries(this.campos.map((c) => [c.campo, c.mensagem]))
  }
}

// O token e os dados do usuário ficam no localStorage, para a sessão sobreviver a um F5.
// Envolvi tudo em try/catch porque alguns navegadores (modo privado) bloqueiam o localStorage.
export function lerSessao() {
  try {
    const bruto = localStorage.getItem(CHAVE_SESSAO)
    return bruto ? JSON.parse(bruto) : null
  } catch {
    return null
  }
}

export function salvarSessao(sessao) {
  try {
    localStorage.setItem(CHAVE_SESSAO, JSON.stringify(sessao))
  } catch {
    // sem localStorage a sessão só dura até recarregar a página
  }
}

export function limparSessao() {
  try {
    localStorage.removeItem(CHAVE_SESSAO)
  } catch {
    // nada a fazer
  }
}

// Mensagem de reserva caso a API não mande o campo "mensagem" no corpo do erro
const MENSAGENS_PADRAO = {
  400: 'Alguns dados estão inválidos. Confira os campos destacados.',
  401: 'Sua sessão expirou. Entre novamente.',
  403: 'Seu perfil não tem permissão para esta ação.',
  404: 'O registro procurado não foi encontrado.',
  409: 'A operação conflita com dados já existentes.',
  502: 'O serviço de predição respondeu de forma inesperada. Tente novamente.',
  503: 'O serviço de predição está indisponível no momento. Tente novamente em instantes.',
}

export async function requisicao(caminho, { metodo = 'GET', corpo, params, autenticado = true } = {}) {
  let url = BASE_URL + caminho
  if (params) {
    const busca = new URLSearchParams()
    Object.entries(params).forEach(([chave, valor]) => {
      if (valor !== undefined && valor !== null && valor !== '') busca.append(chave, valor)
    })
    const texto = busca.toString()
    if (texto) url += `?${texto}`
  }

  const cabecalhos = { Accept: 'application/json' }
  if (corpo !== undefined) cabecalhos['Content-Type'] = 'application/json'
  const sessao = lerSessao()
  if (autenticado && sessao?.token) cabecalhos.Authorization = `Bearer ${sessao.token}`

  let resposta
  try {
    resposta = await fetch(url, {
      method: metodo,
      headers: cabecalhos,
      body: corpo !== undefined ? JSON.stringify(corpo) : undefined,
    })
  } catch {
    // fetch só cai aqui quando nem chegou no servidor (API fora do ar, sem internet)
    throw new ErroApi(0, 'Não foi possível conectar ao servidor. Verifique se a API está no ar.')
  }

  if (resposta.status === 204) return null

  let dados = null
  const tipo = resposta.headers.get('content-type') || ''
  if (tipo.includes('application/json')) {
    dados = await resposta.json().catch(() => null)
  }

  if (!resposta.ok) {
    // Cuidado: no /auth/login o 401 significa só "senha errada", então lá eu NÃO derrubo a sessão.
    // Nas outras rotas, 401 quer dizer token ausente ou expirado, aí sim volto para o Login.
    if (resposta.status === 401 && autenticado) {
      limparSessao()
      window.dispatchEvent(new CustomEvent(EVENTO_SESSAO_EXPIRADA))
    }
    const mensagem = dados?.mensagem || MENSAGENS_PADRAO[resposta.status] || `Erro ${resposta.status}`
    throw new ErroApi(resposta.status, mensagem, dados?.campos || [], dados?.caminho || caminho)
  }

  return dados
}
