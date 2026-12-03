import { useEffect, useState } from 'react'
import { api } from '../api/endpoints'
import { formatarData, formatarPercentual } from '../conteudo/rotulos'
import { TRANSPARENCIA as T } from '../conteudo/transparencia'

const INDISPONIVEL = 'informação indisponível no momento'

// Pega o último número de um texto como "0.35 <= probabilidade < 0.6" (aqui, 0.6)
function extrairCorte(texto) {
  const numeros = String(texto ?? '').match(/\d+(?:[.,]\d+)?/g)
  return numeros ? Number(numeros.at(-1).replace(',', '.')) : null
}

// As chaves das faixas vêm do arquivo de metadados ("Baixo", "Medio"...); comparo sem acento e sem caixa
function faixaDoModelo(faixas, nome) {
  const normalizar = (t) => t.normalize('NFD').replace(/\p{Diacritic}/gu, '').toLowerCase()
  const chave = Object.keys(faixas || {}).find((k) => normalizar(k) === nome)
  return chave ? extrairCorte(faixas[chave]) : null
}

// Tela de Transparência. Os textos vêm de conteudo/transparencia.js; versão, data de treino,
// métricas e faixas vêm da API (GET /modelo/info), que lê os metadados gerados no treino.
export default function Transparencia() {
  const [info, setInfo] = useState(null)
  const [carregando, setCarregando] = useState(true)

  useEffect(() => {
    let ativo = true
    api
      .modeloInfo()
      .then((dados) => ativo && setInfo(dados))
      .catch(() => ativo && setInfo(null))
      .finally(() => ativo && setCarregando(false))
    return () => {
      ativo = false
    }
  }, [])

  const m = info?.metricas || {}
  const baixoAte = faixaDoModelo(info?.faixasRisco, 'baixo')
  const medioAte = faixaDoModelo(info?.faixasRisco, 'medio')
  const valor = (v, formatar) => <ValorDoModelo valor={v} formatar={formatar} carregando={carregando} />

  return (
    <section className="pagina-texto">
      <header className="pagina-cabecalho">
        <div>
          <h1>Transparência do modelo</h1>
          <p className="texto-suave">
            Como o sistema chega à faixa de risco, com quais dados e quais são os seus limites.
          </p>
        </div>
      </header>

      <div className="cartao destaque-info">
        <div>
          <span>Versão do modelo</span>
          <strong>{valor(info?.versao)}</strong>
        </div>
        <div>
          <span>Data do treino</span>
          <strong>{valor(info?.dataTreino, formatarData)}</strong>
        </div>
        <div>
          <span>Métrica principal</span>
          <strong>{T.metricaPrincipal.nome}</strong>
        </div>
      </div>

      <article className="cartao">
        <h2>Para que serve</h2>
        <p>{T.finalidade}</p>
        <p>
          O sistema <strong>não decide</strong> o desfecho da demanda. Ele indica uma faixa de risco para ajudar a
          priorizar o trabalho. Qualquer resultado pode ser levado à revisão humana.
        </p>
      </article>

      <article className="cartao">
        <h2>Dados usados</h2>
        <p>
          <strong>Fonte:</strong> {T.dados.fonte}
        </p>
        <p>
          <strong>Período:</strong> {T.dados.periodo} · <strong>Volume:</strong> {T.dados.quantidade}
        </p>
        <h3>Informações que o modelo considera</h3>
        <ul>
          {T.dados.atributos.map((a) => (
            <li key={a}>{a}</li>
          ))}
        </ul>
        <h3>Informações retiradas de propósito</h3>
        <ul>
          {T.dados.removidos.map((r) => (
            <li key={r.coluna}>
              <strong>{r.coluna}:</strong> {r.motivo}
            </li>
          ))}
        </ul>
      </article>

      <article className="cartao">
        <h2>Desempenho</h2>
        <p>{T.metricaPrincipal.porque}</p>
        <div className="metricas">
          <Metrica nome="Recall" ajuda="dos casos não resolvidos, quantos o modelo identifica">
            {valor(m.recall, formatarPercentual)}
          </Metrica>
          <Metrica nome="Precisão" ajuda="dos casos marcados como risco, quantos de fato não se resolveram">
            {valor(m.precision, formatarPercentual)}
          </Metrica>
          <Metrica nome="F1" ajuda="equilíbrio entre recall e precisão">
            {valor(m.f1_score, formatarPercentual)}
          </Metrica>
          <Metrica nome="ROC-AUC" ajuda="capacidade geral de separar os dois grupos">
            {valor(m.roc_auc, formatarPercentual)}
          </Metrica>
        </div>
        <p className="texto-suave">Medido em um conjunto de teste separado, que o modelo não viu durante o treino.</p>

        <h3>Como as faixas são definidas</h3>
        {carregando || baixoAte === null || medioAte === null ? (
          <p>{valor(null)}</p>
        ) : (
          <ul>
            <li>
              <strong>Risco baixo:</strong> probabilidade abaixo de {formatarPercentual(baixoAte)}
            </li>
            <li>
              <strong>Risco médio:</strong> de {formatarPercentual(baixoAte)} até abaixo de{' '}
              {formatarPercentual(medioAte)}
            </li>
            <li>
              <strong>Risco alto:</strong> {formatarPercentual(medioAte)} ou mais
            </li>
          </ul>
        )}
      </article>

      <article className="cartao">
        <h2>Limitações conhecidas</h2>
        <ul>
          {T.limitacoes.map((l) => (
            <li key={l}>{l}</li>
          ))}
        </ul>
        <h3>Não use o sistema para</h3>
        <ul>
          {T.usosIndevidos.map((u) => (
            <li key={u}>{u}</li>
          ))}
        </ul>
      </article>
    </section>
  )
}

function Metrica({ nome, ajuda, children }) {
  return (
    <div className="metrica">
      <span>{nome}</span>
      <strong>{children}</strong>
      <small>{ajuda}</small>
    </div>
  )
}

// Valor vindo de GET /modelo/info. Se a chamada falhou ou o campo não veio, avisa em vez de inventar.
function ValorDoModelo({ valor, formatar = (v) => v, carregando }) {
  if (carregando) return <span className="texto-suave">carregando…</span>
  if (valor === null || valor === undefined || valor === '') {
    return <span className="texto-suave">{INDISPONIVEL}</span>
  }
  return <>{formatar(valor)}</>
}
