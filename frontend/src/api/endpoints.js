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

  // Auditoria (só GESTOR). Os filtros vazios não vão na URL (ver requisicao em cliente.js)
  auditoria: (filtros) => requisicao('/auditoria/predicoes', { params: filtros }),
}
