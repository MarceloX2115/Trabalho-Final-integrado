// Aqui eu traduzo o que a API devolve para a linguagem de quem usa o sistema (ouvidoria/fiscalização).
// O usuário não é cientista de dados, então a tela fala "Risco alto" e não "probabilidade 0,73 da classe 1".

export const FAIXAS = {
  BAIXO: {
    titulo: 'Risco baixo',
    frase: 'Esta reclamação tende a ser resolvida na mediação.',
    orientacao: 'Siga o acompanhamento padrão da demanda.',
    classe: 'baixo',
  },
  MEDIO: {
    titulo: 'Risco médio',
    frase: 'Há chance relevante de esta reclamação não ser resolvida na mediação.',
    orientacao: 'Acompanhe de perto os prazos de resposta da operadora.',
    classe: 'medio',
  },
  ALTO: {
    titulo: 'Risco alto',
    frase: 'Esta reclamação tem risco alto de não ser resolvida na mediação.',
    orientacao: 'Considere priorizar o acompanhamento desta demanda.',
    classe: 'alto',
  },
}

export function faixa(codigo) {
  return FAIXAS[codigo] || { titulo: codigo || '—', frase: '', orientacao: '', classe: 'neutro' }
}

// Nomes dos atributos do modelo -> rótulos legíveis.
// Se o modelo devolver os nomes com o prefixo do ColumnTransformer (ex.: "cat__assunto_Cobertura"),
// eu acho o rótulo pelo trecho do nome e mostro a categoria entre parênteses.
// Deixei registro_operadora antes de outros nomes curtos para não confundir na busca pelo prefixo.
const ATRIBUTOS = [
  ['registro_operadora', 'Operadora'],
  ['natureza_nip', 'Natureza da NIP'],
  ['tipo_plano', 'Tipo de plano'],
  ['mes_abertura', 'Mês de abertura'],
  ['assunto', 'Assunto da reclamação'],
  ['forma_contato_ans', 'Forma de contato com a ANS'],
  ['modalidade_operadora', 'Modalidade da operadora'],
  ['epoca_adesao_plano', 'Época de adesão ao plano'],
  ['tipos_coberturas_contratadas', 'Tipos de coberturas contratadas'],
  ['uf_local_atendimento', 'UF do local de atendimento'],
  ['uf', 'UF'],
]

export function rotuloFator(nomeBruto) {
  const nome = String(nomeBruto || '')
  const semPrefixo = nome.replace(/^[a-z]+__/, '')
  for (const [chave, rotulo] of ATRIBUTOS) {
    if (semPrefixo === chave) return rotulo
    if (semPrefixo.startsWith(`${chave}_`)) {
      const categoria = semPrefixo.slice(chave.length + 1)
      return categoria ? `${rotulo} (${categoria})` : rotulo
    }
  }
  return nome
}

export const STATUS_REVISAO = {
  PENDENTE: { texto: 'Revisão pendente', classe: 'pendente' },
  APROVADO: { texto: 'Revisão aprovada', classe: 'aprovado' },
  REJEITADO: { texto: 'Revisão rejeitada', classe: 'rejeitado' },
}

// Funções de formatação no padrão brasileiro (dd/mm/aaaa, vírgula decimal)
export function formatarDataHora(iso) {
  if (!iso) return '—'
  const data = new Date(iso)
  if (Number.isNaN(data.getTime())) return iso
  return data.toLocaleString('pt-BR', { dateStyle: 'short', timeStyle: 'short' })
}

export function formatarData(iso) {
  if (!iso) return '—'
  const [ano, mes, dia] = String(iso).slice(0, 10).split('-')
  return dia && mes && ano ? `${dia}/${mes}/${ano}` : iso
}

export function formatarPercentual(valor) {
  if (valor === null || valor === undefined) return '—'
  return `${(Number(valor) * 100).toLocaleString('pt-BR', { maximumFractionDigits: 1 })}%`
}
