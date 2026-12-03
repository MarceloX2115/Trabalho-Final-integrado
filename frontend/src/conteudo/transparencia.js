// Conteúdo da tela de Transparência: uma versão simplificada do model card, para o usuário final.
// Separei os textos do componente para o grupo conseguir atualizar sem mexer no JSX.
// TODO: preencher os campos que estão null com os valores do model card oficial.
// Enquanto estiverem null, a tela mostra a marcação amarela "a preencher", para eu não esquecer.

export const TRANSPARENCIA = {
  versaoModelo: null, // ex.: '1.0.0' (igual ao metadados.json do modelo)
  dataTreino: null, // ex.: '2026-11-28'

  finalidade:
    'Estimar, no momento do registro, se uma demanda NIP tende a não ser resolvida na mediação, ' +
    'para que a ouvidoria ou a fiscalização priorize o acompanhamento dos casos de maior risco.',

  dados: {
    fonte:
      'Demandas dos consumidores – NIP (Notificação de Intermediação Preliminar), Agência Nacional de ' +
      'Saúde Suplementar (ANS), Portal Brasileiro de Dados Abertos.',
    periodo: null, // ex.: 'demandas de 2023 a 2025'
    quantidade: null, // ex.: '120 mil demandas após o tratamento'
    atributos: [
      'Assunto da reclamação',
      'Natureza da NIP (assistencial ou não assistencial)',
      'Tipo de plano',
      'Operadora (registro ANS)',
      'UF',
      'Mês de abertura (a data exata não é usada pelo modelo)',
    ],
    removidos: [
      {
        coluna: 'Situação da NIP',
        motivo: 'Só é preenchida depois da mediação. Usá-la seria "colar" a resposta (vazamento de dados).',
      },
      // TODO: incluir as outras colunas removidas, com a justificativa do model card
    ],
  },

  metricaPrincipal: {
    nome: 'Recall (sensibilidade)',
    porque:
      'O erro mais grave é deixar passar uma reclamação que não vai se resolver: o beneficiário pode ficar ' +
      'sem atendimento. O recall mede quantos desses casos o modelo consegue identificar.',
  },

  // Métricas no conjunto de teste, em número de 0 a 1 (ex.: 0.81 vira 81% na tela)
  metricas: {
    recall: null,
    precisao: null,
    f1: null,
    rocAuc: null,
  },

  faixas: {
    // Cortes de probabilidade de cada faixa (vêm do modelo e estão documentados no model card)
    baixoAte: null, // ex.: 0.4
    medioAte: null, // ex.: 0.7
  },

  limitacoes: [
    'O modelo aprende com demandas passadas: mudanças recentes em regras da ANS ou no comportamento das operadoras podem não estar refletidas.',
    'Não lê o texto da reclamação, só os campos estruturados do formulário.',
    'O resultado é uma estimativa de risco, não uma certeza. Casos individuais podem fugir do padrão.',
    // TODO: incluir as limitações encontradas na análise de erros (ex.: UFs com poucos dados)
  ],

  usosIndevidos: [
    'Decidir sozinho o desfecho de uma demanda, sem análise humana.',
    'Avaliar ou punir operadoras, beneficiários ou servidores individualmente.',
    'Tentar identificar o beneficiário a partir dos dados da demanda.',
  ],
}
