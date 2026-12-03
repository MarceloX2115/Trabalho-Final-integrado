// Textos da tela de Privacidade. Escrevi com base no que o sistema realmente guarda
// (entidades Usuario, DemandaAnalise, Predicao e PedidoRevisao) e no documento de governança.
// TODO: preencher controlador, encarregado e prazos de retenção (aparecem como "a definir" enquanto forem null).

export const PRIVACIDADE = {
  controlador: null, // ex.: 'Operadora X (ouvidoria)' ou 'ANS' — conforme o documento de governança
  encarregado: null, // ex.: 'encarregado@exemplo.com'

  coleta: [
    {
      grupo: 'Dados da demanda',
      itens: 'Assunto, natureza da NIP, tipo de plano, registro ANS da operadora, UF e data de abertura.',
      finalidade: 'Registrar a demanda e estimar o risco de ela não ser resolvida na mediação.',
    },
    {
      grupo: 'Dados de quem usa o sistema',
      itens: 'Nome, e-mail, perfil (operador ou gestor) e a senha guardada como hash BCrypt (irreversível).',
      finalidade: 'Autenticar o acesso e controlar o que cada perfil pode ver e fazer.',
    },
    {
      grupo: 'Registro das predições',
      itens:
        'Entrada analisada, resultado, probabilidade, faixa de risco, principais fatores, versão do modelo, usuário e data/hora.',
      finalidade: 'Auditoria, rastreabilidade das decisões e atendimento a pedidos de revisão humana.',
    },
    {
      grupo: 'Pedidos de revisão humana',
      itens: 'Predição ligada, quem pediu, motivo, status e data.',
      finalidade: 'Garantir a revisão de decisões automatizadas (LGPD, art. 20).',
    },
  ],

  naoColetamos: [
    'Nome, CPF, número de carteirinha ou contato do beneficiário.',
    'O texto livre da reclamação.',
  ],

  minimizacao:
    'O formulário pede a data completa porque ela faz parte do registro da demanda. Para o modelo, a data é ' +
    'generalizada em mês, já que a data exata, junto com UF e operadora, poderia ajudar a identificar o ' +
    'beneficiário (princípio da necessidade).',

  retencao: {
    predicoes: null, // ex.: '5 anos, para fins de auditoria'
    usuarios: null, // ex.: 'enquanto a conta estiver ativa'
  },

  acesso: [
    { perfil: 'Operador', pode: 'Cadastrar demandas, gerar predições e pedir revisão apenas das próprias demandas.' },
    { perfil: 'Gestor/auditor', pode: 'Consultar o histórico geral, filtrar, ver e decidir os pedidos de revisão.' },
    { perfil: 'Equipe técnica (custodiante)', pode: 'Manter a infraestrutura e o banco, sem uso dos dados para outros fins.' },
  ],

  seguranca: [
    'Acesso só com login; o token JWT expira e é exigido em toda requisição.',
    'As permissões são checadas no servidor, não apenas na tela.',
    'Senhas guardadas com hash BCrypt.',
    'Conexão com o banco de dados criptografada (SSL).',
  ],
}
