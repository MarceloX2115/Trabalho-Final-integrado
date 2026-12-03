// Regras de validação do formulário de demanda.
// Copiei as mesmas regras do DemandaRequest do back-end (que vêm das regras de qualidade da governança)
// e usei as mesmas mensagens, para o usuário ver o mesmo texto venha o erro do front ou da API.
// Valido no front para a pessoa corrigir na hora; a validação que vale de verdade é a da API,
// porque alguém pode chamar a API sem passar pela tela.
//
// TODO: trocar SUGESTOES_ASSUNTO e SUGESTOES_TIPO_PLANO pelos valores do input_schema.json do modelo.
// As categorias precisam estar escritas EXATAMENTE como no treino, senão o modelo não reconhece.

// As 27 siglas aceitas pela API (mesmo regex do DemandaRequest)
export const UFS = [
  'AC', 'AL', 'AP', 'AM', 'BA', 'CE', 'DF', 'ES', 'GO', 'MA', 'MT', 'MS', 'MG', 'PA',
  'PB', 'PR', 'PE', 'PI', 'RJ', 'RN', 'RS', 'RO', 'RR', 'SC', 'SP', 'SE', 'TO',
]

export const NATUREZAS_NIP = ['Assistencial', 'Não Assistencial']

export const SUGESTOES_TIPO_PLANO = [
  'Coletivo empresarial',
  'Coletivo por adesão',
  'Individual ou familiar',
]

export const SUGESTOES_ASSUNTO = [
  'Cobertura assistencial',
]

// Data de hoje no formato AAAA-MM-DD, no fuso local (toISOString sozinho usaria UTC e
// depois das 21h já seria "amanhã", bloqueando a data de hoje)
export function hojeISO() {
  const agora = new Date()
  const local = new Date(agora.getTime() - agora.getTimezoneOffset() * 60000)
  return local.toISOString().slice(0, 10)
}

// Devolve { campo: mensagem } só com os campos inválidos. Objeto vazio = formulário ok.
export function validarDemanda(d) {
  const erros = {}
  const assunto = (d.assunto || '').trim()
  if (!assunto) erros.assunto = 'O assunto é obrigatório'
  else if (assunto.length > 150) erros.assunto = 'O assunto deve ter no máximo 150 caracteres'

  if (!d.naturezaNip) erros.naturezaNip = 'A natureza da NIP é obrigatória'
  else if (!NATUREZAS_NIP.includes(d.naturezaNip)) {
    erros.naturezaNip = "A natureza da NIP deve ser 'Assistencial' ou 'Não Assistencial'"
  }

  const tipoPlano = (d.tipoPlano || '').trim()
  if (!tipoPlano) erros.tipoPlano = 'O tipo de plano é obrigatório'
  else if (tipoPlano.length > 60) erros.tipoPlano = 'O tipo de plano deve ter no máximo 60 caracteres'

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

  const formaContato = (d.formaContatoAns || '').trim()
  if (!formaContato) erros.formaContatoAns = 'A forma de contato com a ANS é obrigatória'
  else if (formaContato.length > 100) {
    erros.formaContatoAns = 'A forma de contato com a ANS deve ter no máximo 100 caracteres'
  }

  // Campos opcionais: só valido o tamanho quando a pessoa preencheu
  if ((d.modalidadeOperadora || '').trim().length > 100) {
    erros.modalidadeOperadora = 'A modalidade da operadora deve ter no máximo 100 caracteres'
  }
  if ((d.epocaAdesaoPlano || '').trim().length > 100) {
    erros.epocaAdesaoPlano = 'A época de adesão ao plano deve ter no máximo 100 caracteres'
  }
  if ((d.tiposCoberturasContratadas || '').trim().length > 100) {
    erros.tiposCoberturasContratadas = 'Os tipos de coberturas contratadas devem ter no máximo 100 caracteres'
  }

  const ufAtendimento = (d.ufLocalAtendimento || '').trim().toUpperCase()
  if (ufAtendimento && !UFS.includes(ufAtendimento)) {
    erros.ufLocalAtendimento = 'A UF do local de atendimento deve ser uma das 27 siglas de unidades federativas do Brasil'
  }

  return erros
}
