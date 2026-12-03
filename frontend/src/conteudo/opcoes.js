// Regras de validação do formulário de demanda.
// Copiei as mesmas regras do DemandaRequest do back-end (que vêm das regras de qualidade da governança)
// e usei as mesmas mensagens, para o usuário ver o mesmo texto venha o erro do front ou da API.
// Valido no front para a pessoa corrigir na hora; a validação que vale de verdade é a da API,
// porque alguém pode chamar a API sem passar pela tela.
//
// As listas vêm de valores_validos.json, cópia de model-service/valores_validos.json (o mesmo arquivo
// que o back-end usa). As categorias precisam estar escritas EXATAMENTE como no treino do modelo.
// Se o arquivo do modelo mudar, copie de novo para cá e para backend/src/main/resources.
import VALORES from './valores_validos.json'

// As 27 siglas aceitas pela API
export const UFS = VALORES.UF_BENEFICIARIO
export const NATUREZAS_NIP = VALORES.NATUREZA_NIP
export const FORMAS_CONTATO_ANS = VALORES.FORMA_CONTATO_ANS
export const MODALIDADES_OPERADORA = VALORES.MODALIDADE_OPERADORA
export const TIPOS_PLANO = VALORES.TIPO_PLANO_CONTRATADO
export const EPOCAS_ADESAO_PLANO = VALORES.EPOCA_ADESAO_PLANO
export const TIPOS_COBERTURAS = VALORES.TIPOS_COBERTURAS_CONTRATADAS

// O assunto vem no formato "Produto ou Plano >> Cobertura >> Reembolso". Na lista mostro só a última
// parte ("Reembolso"), agrupada pela parte do meio ("Cobertura"), mas o valor enviado é o texto completo.
const partesDoAssunto = (valor) => valor.split('>>').map((p) => p.trim())

// Também uso nas telas de Resultado, Minhas análises e Auditoria (com o texto completo no title)
export const rotuloAssunto = (valor) => (valor ? partesDoAssunto(valor).at(-1) : valor)

export const GRUPOS_ASSUNTO = VALORES.ASSUNTO.reduce((grupos, valor) => {
  const partes = partesDoAssunto(valor)
  const grupo = partes.length > 2 ? partes.at(-2) : 'Outros'
  const existente = grupos.find((g) => g.grupo === grupo)
  const opcao = { valor, rotulo: rotuloAssunto(valor) }
  if (existente) existente.opcoes.push(opcao)
  else grupos.push({ grupo, opcoes: [opcao] })
  return grupos
}, [])

// Data de hoje no formato AAAA-MM-DD, no fuso local (toISOString sozinho usaria UTC e
// depois das 21h já seria "amanhã", bloqueando a data de hoje)
export function hojeISO() {
  const agora = new Date()
  const local = new Date(agora.getTime() - agora.getTimezoneOffset() * 60000)
  return local.toISOString().slice(0, 10)
}

// Mesma regra do back-end: o valor (sem espaços nas pontas) precisa estar exatamente na lista
const naLista = (lista, valor) => lista.includes((valor || '').trim())

// Devolve { campo: mensagem } só com os campos inválidos. Objeto vazio = formulário ok.
export function validarDemanda(d) {
  const erros = {}
  if (!(d.assunto || '').trim()) erros.assunto = 'O assunto é obrigatório'
  else if (!naLista(VALORES.ASSUNTO, d.assunto)) erros.assunto = 'Escolha um assunto da lista'

  if (!d.naturezaNip) erros.naturezaNip = 'A natureza da NIP é obrigatória'
  else if (!NATUREZAS_NIP.includes(d.naturezaNip)) {
    erros.naturezaNip = "A natureza da NIP deve ser 'Assistencial' ou 'Não Assistencial'"
  }

  if (!(d.tipoPlano || '').trim()) erros.tipoPlano = 'O tipo de plano é obrigatório'
  else if (!naLista(TIPOS_PLANO, d.tipoPlano)) erros.tipoPlano = 'Escolha um tipo de plano da lista'

  const registro = (d.registroOperadora || '').trim()
  if (!registro) erros.registroOperadora = 'O registro da operadora é obrigatório'
  else if (!/^\d{6}$/.test(registro)) {
    erros.registroOperadora = 'O registro da operadora deve ter exatamente 6 dígitos numéricos'
  }

  const uf = (d.uf || '').trim().toUpperCase()
  if (!uf) erros.uf = 'A UF é obrigatória'
  else if (!UFS.includes(uf)) erros.uf = 'A UF deve ser uma das 27 siglas de unidades federativas do Brasil'

  if (!d.dataAbertura) erros.dataAbertura = 'A data de abertura é obrigatória'
  else if (d.dataAbertura > hojeISO()) erros.dataAbertura = 'A data de abertura não pode ser futura'

  if (!(d.formaContatoAns || '').trim()) erros.formaContatoAns = 'A forma de contato com a ANS é obrigatória'
  else if (!naLista(FORMAS_CONTATO_ANS, d.formaContatoAns)) {
    erros.formaContatoAns = 'Escolha uma forma de contato da lista'
  }

  // Campos opcionais: só valido quando a pessoa escolheu um valor
  if ((d.modalidadeOperadora || '').trim() && !naLista(MODALIDADES_OPERADORA, d.modalidadeOperadora)) {
    erros.modalidadeOperadora = 'Escolha uma modalidade da lista'
  }
  if ((d.epocaAdesaoPlano || '').trim() && !naLista(EPOCAS_ADESAO_PLANO, d.epocaAdesaoPlano)) {
    erros.epocaAdesaoPlano = 'Escolha uma época de adesão da lista'
  }
  if ((d.tiposCoberturasContratadas || '').trim() && !naLista(TIPOS_COBERTURAS, d.tiposCoberturasContratadas)) {
    erros.tiposCoberturasContratadas = 'Escolha uma cobertura da lista'
  }

  const ufAtendimento = (d.ufLocalAtendimento || '').trim().toUpperCase()
  if (ufAtendimento && !UFS.includes(ufAtendimento)) {
    erros.ufLocalAtendimento = 'A UF do local de atendimento deve ser uma das 27 siglas de unidades federativas do Brasil'
  }

  return erros
}
