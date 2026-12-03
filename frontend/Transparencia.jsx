import { APreencher } from '../components/Comuns'
import { formatarData, formatarPercentual } from '../conteudo/rotulos'
import { TRANSPARENCIA as T } from '../conteudo/transparencia'

// Tela de Transparência. Todo o texto vem de conteudo/transparencia.js.
export default function Transparencia() {
  const m = T.metricas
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
          <strong>
            <APreencher valor={T.versaoModelo} texto="a preencher" />
          </strong>
        </div>
        <div>
          <span>Data do treino</span>
          <strong>
            <APreencher valor={T.dataTreino} formatar={formatarData} texto="a preencher" />
          </strong>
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
          <strong>Período:</strong> <APreencher valor={T.dados.periodo} /> · <strong>Volume:</strong>{' '}
          <APreencher valor={T.dados.quantidade} />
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
          <Metrica nome="Recall" valor={m.recall} ajuda="dos casos não resolvidos, quantos o modelo identifica" />
          <Metrica nome="Precisão" valor={m.precisao} ajuda="dos casos marcados como risco, quantos de fato não se resolveram" />
          <Metrica nome="F1" valor={m.f1} ajuda="equilíbrio entre recall e precisão" />
          <Metrica nome="ROC-AUC" valor={m.rocAuc} ajuda="capacidade geral de separar os dois grupos" />
        </div>
        <p className="texto-suave">Medido em um conjunto de teste separado, que o modelo não viu durante o treino.</p>

        <h3>Como as faixas são definidas</h3>
        <ul>
          <li>
            <strong>Risco baixo:</strong> probabilidade até{' '}
            <APreencher valor={T.faixas.baixoAte} formatar={formatarPercentual} texto="a preencher" />
          </li>
          <li>
            <strong>Risco médio:</strong> acima disso e até{' '}
            <APreencher valor={T.faixas.medioAte} formatar={formatarPercentual} texto="a preencher" />
          </li>
          <li>
            <strong>Risco alto:</strong> acima de{' '}
            <APreencher valor={T.faixas.medioAte} formatar={formatarPercentual} texto="a preencher" />
          </li>
        </ul>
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

function Metrica({ nome, valor, ajuda }) {
  return (
    <div className="metrica">
      <span>{nome}</span>
      <strong>
        <APreencher valor={valor} formatar={formatarPercentual} texto="a preencher" />
      </strong>
      <small>{ajuda}</small>
    </div>
  )
}
