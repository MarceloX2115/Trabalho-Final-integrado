import { faixa, rotuloFator, STATUS_REVISAO } from '../conteudo/rotulos'

// Componentes pequenos que reaproveito em várias telas

// Caixa de mensagem (erro, aviso ou sucesso). Se vier a lista de campos da API, mostro em tópicos.
export function Alerta({ tipo = 'erro', titulo, children, campos }) {
  if (!children && !titulo) return null
  return (
    <div className={`alerta alerta-${tipo}`} role={tipo === 'erro' ? 'alert' : 'status'}>
      {titulo && <strong>{titulo}</strong>}
      {children && <div>{children}</div>}
      {campos?.length > 0 && (
        <ul>
          {campos.map((c) => (
            <li key={c.campo}>{c.mensagem}</li>
          ))}
        </ul>
      )}
    </div>
  )
}

// Aviso obrigatório na tela de resultado: o sistema é apoio à decisão.
// Uso o texto que vem da própria API (campo aviso do PredicaoResponse).
export function AvisoApoioDecisao({ texto }) {
  return (
    <div className="aviso-decisao" role="note">
      <span aria-hidden="true">ⓘ</span>
      <p>
        <strong>{texto || 'Este resultado é apoio à decisão e não substitui a análise humana'}.</strong>{' '}
        A decisão final sobre a demanda é sempre de uma pessoa.
      </p>
    </div>
  )
}

export function SeloFaixa({ codigo }) {
  const f = faixa(codigo)
  return <span className={`selo selo-${f.classe}`}>{f.titulo}</span>
}

export function SeloRevisao({ status }) {
  const s = STATUS_REVISAO[status]
  if (!s) return <span className="selo selo-neutro">Sem pedido</span>
  return <span className={`selo selo-${s.classe}`}>{s.texto}</span>
}

// Mostra o valor ou, se ainda estiver vazio, uma marcação amarela "a preencher"
export function APreencher({ valor, formatar = (v) => v, texto = 'a preencher com o model card' }) {
  if (valor === null || valor === undefined || valor === '') {
    return <span className="a-preencher">{texto}</span>
  }
  return <>{formatar(valor)}</>
}

// Lista dos principais fatores. A barra é proporcional ao peso de cada fator
// e a cor mostra se ele aumenta (vermelho) ou diminui (verde) o risco.
export function ListaFatores({ fatores }) {
  if (!fatores?.length) {
    return <p className="texto-suave">O modelo não informou fatores para esta predição.</p>
  }
  const maior = Math.max(...fatores.map((f) => Math.abs(Number(f.contribuicao) || 0)), 0.0001)
  return (
    <ul className="fatores">
      {fatores.map((f, i) => {
        const valor = Number(f.contribuicao) || 0
        const aumenta = valor > 0
        const neutro = valor === 0
        return (
          <li key={`${f.atributo}-${i}`}>
            <div className="fator-linha">
              <span className="fator-nome">{rotuloFator(f.atributo)}</span>
              <span className={`fator-efeito ${neutro ? '' : aumenta ? 'aumenta' : 'diminui'}`}>
                {neutro ? 'efeito neutro' : aumenta ? '▲ aumenta o risco' : '▼ diminui o risco'}
              </span>
            </div>
            <div className="fator-barra" aria-hidden="true">
              <span
                className={aumenta ? 'aumenta' : 'diminui'}
                style={{ width: `${Math.max((Math.abs(valor) / maior) * 100, 4)}%` }}
              />
            </div>
          </li>
        )
      })}
    </ul>
  )
}

export function Carregando({ texto = 'Carregando…' }) {
  return (
    <div className="carregando" role="status">
      <span className="spinner" aria-hidden="true" />
      {texto}
    </div>
  )
}
