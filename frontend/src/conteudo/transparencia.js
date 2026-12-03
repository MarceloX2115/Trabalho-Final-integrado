// Conteúdo da tela de Transparência: uma versão simplificada do model card, para o usuário final.
// Separei os textos do componente para o grupo conseguir atualizar sem mexer no JSX.
// Versão, data de treino, métricas e cortes das faixas não ficam aqui: a tela busca em GET /modelo/info,
// que lê o arquivo de metadados gerado no treino.

export const TRANSPARENCIA = {
  finalidade:
    'Estimar, no momento do registro, se uma demanda NIP tende a não ser resolvida na mediação, ' +
    'para que a ouvidoria ou a fiscalização priorize o acompanhamento dos casos de maior risco.',

  dados: {
    fonte:
      'Demandas dos consumidores – NIP (Notificação de Intermediação Preliminar), Agência Nacional de ' +
      'Saúde Suplementar (ANS), Portal Brasileiro de Dados Abertos.',
    periodo: 'demandas registradas em 2025',
    quantidade: '325.101 demandas na base original',
    atributos: [
      'Mês de abertura (a data exata não é usada pelo modelo)',
      'Forma de contato com a ANS',
      'Assunto',
      'Operadora (registro ANS)',
      'Modalidade da operadora',
      'Tipo de plano',
      'Época de adesão',
      'Coberturas contratadas',
      'UF do beneficiário',
      'UF do local de atendimento',
      'Natureza da NIP (assistencial ou não assistencial)',
    ],
    removidos: [
      {
        coluna:
          'Situação e classificação da NIP, resposta do beneficiário, data e status do auto e número do processo',
        motivo: 'Só existem depois da mediação. Usá-los seria "colar" a resposta (vazamento de dados).',
      },
      {
        coluna: 'Idade, sexo, município do beneficiário e município do atendimento',
        motivo: 'Proteção de dados: minimização e não discriminação.',
      },
    ],
  },

  metricaPrincipal: {
    nome: 'Recall (sensibilidade)',
    porque:
      'O erro mais grave é deixar passar uma reclamação que não vai se resolver: o beneficiário pode ficar ' +
      'sem atendimento. O recall mede quantos desses casos o modelo consegue identificar.',
  },

  limitacoes: [
    'O modelo aprende com demandas passadas: mudanças recentes em regras da ANS ou no comportamento das operadoras podem não estar refletidas.',
    'Não lê o texto da reclamação, só os campos estruturados do formulário.',
    'O resultado é uma estimativa de risco, não uma certeza. Casos individuais podem fugir do padrão.',
    'Demandas encerradas sem resposta do consumidor são consideradas resolvidas, conforme a regra da ANS, o que pode subestimar o risco.',
    'Desempenho modesto: o modelo prioriza encontrar os casos de risco (recall) e por isso gera alertas falsos.',
  ],

  usosIndevidos: [
    'Decidir sozinho o desfecho de uma demanda, sem análise humana.',
    'Avaliar ou punir operadoras, beneficiários ou servidores individualmente.',
    'Tentar identificar o beneficiário a partir dos dados da demanda.',
  ],
}
