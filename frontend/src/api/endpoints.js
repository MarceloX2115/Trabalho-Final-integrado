// Deixei uma função para cada endpoint da API. Os nomes dos campos seguem os DTOs do back-end
// (DemandaRequest, PredicaoResponse etc.), que conferi no Swagger antes de ligar as telas.
import { requisicao } from './cliente'

export const api = {
  // Autenticação
  login: (email, senha) =>
    requisicao('/auth/login', { metodo: 'POST', corpo: { email, senha }, autenticado: false }),
  usuarioLogado: () => requisicao('/usuarios/me'),
  listarUsuarios: () => requisicao('/usuarios'), // só GESTOR

  // Demandas (CRUD)
  criarDemanda: (dados) => requisicao('/demandas', { metodo: 'POST', corpo: dados }),
  listarDemandas: () => requisicao('/demandas'),
  buscarDemanda: (id) => requisicao(`/demandas/${id}`),
  atualizarDemanda: (id, dados) => requisicao(`/demandas/${id}`, { metodo: 'PUT', corpo: dados }),
  excluirDemanda: (id) => requisicao(`/demandas/${id}`, { metodo: 'DELETE' }),

  // Predições
  gerarPredicao: (demandaId) => requisicao(`/demandas/${demandaId}/predicoes`, { metodo: 'POST' }),
  predicoesDaDemanda: (demandaId) => requisicao(`/demandas/${demandaId}/predicoes`),
  predicoesDoUsuario: (usuarioId) => requisicao(`/usuarios/${usuarioId}/predicoes`),

  // Revisão humana (LGPD, art. 20): o pedido fica ligado à predição pelo id
  solicitarRevisao: (predicaoId, motivo) =>
    requisicao(`/predicoes/${predicaoId}/revisoes`, { metodo: 'POST', corpo: { motivo } }),
  revisoesDaPredicao: (predicaoId) => requisicao(`/predicoes/${predicaoId}/revisoes`),
  decidirRevisao: (pedidoId, status) =>
    requisicao(`/revisoes/${pedidoId}/status`, { metodo: 'PUT', corpo: { status } }), // só GESTOR

  // Informações do modelo (qualquer usuário logado): versão, data de treino, métricas e faixas
  modeloInfo: () => requisicao('/modelo/info'),

  // Auditoria (só GESTOR). Traduz os filtros da tela para os parâmetros da API, omitindo os vazios,
  // e converte cada item da página no formato { predicao, assunto, uf, revisao } usado em Auditoria.jsx.
  // O demandaId é copiado de item.demanda.id porque a tela monta o link da demanda com p.demandaId.
  auditoria: async (filtros = {}) => {
    const params = {
      dataInicio: filtros.inicio,
      dataFim: filtros.fim,
      usuarioId: filtros.usuarioId,
      faixa: filtros.faixa,
      comRevisao: filtros.comRevisao,
      size: 200,
    }
    Object.keys(params).forEach((chave) => {
      const valor = params[chave]
      if (valor === undefined || valor === null || valor === '') delete params[chave]
    })
    const pagina = await requisicao('/auditoria/predicoes', { params })
    return (pagina?.itens || []).map((item) => ({
      predicao: { ...item, demandaId: item.demanda?.id },
      assunto: item.demanda?.assunto,
      uf: item.demanda?.uf,
      revisao: item.revisao ?? null,
    }))
  },
}
