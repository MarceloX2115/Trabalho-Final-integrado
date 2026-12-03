import { APreencher } from '../components/Comuns'
import { PRIVACIDADE as P } from '../conteudo/privacidade'

// Tela de Privacidade (LGPD): o que coleto, para quê, por quanto tempo e quem acessa.
// Os textos ficam em conteudo/privacidade.js.
export default function Privacidade() {
  return (
    <section className="pagina-texto">
      <header className="pagina-cabecalho">
        <div>
          <h1>Privacidade</h1>
          <p className="texto-suave">
            Quais dados o sistema coleta, para quê, por quanto tempo guarda e quem tem acesso (LGPD).
          </p>
        </div>
      </header>

      <article className="cartao">
        <h2>O que coletamos e para quê</h2>
        <div className="tabela-envoltorio">
          <table className="tabela">
            <thead>
              <tr>
                <th>Dados</th>
                <th>O que inclui</th>
                <th>Finalidade</th>
              </tr>
            </thead>
            <tbody>
              {P.coleta.map((c) => (
                <tr key={c.grupo}>
                  <td>
                    <strong>{c.grupo}</strong>
                  </td>
                  <td>{c.itens}</td>
                  <td>{c.finalidade}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
        <h3>O que não coletamos</h3>
        <ul>
          {P.naoColetamos.map((n) => (
            <li key={n}>{n}</li>
          ))}
        </ul>
        <h3>Uso mínimo dos dados</h3>
        <p>{P.minimizacao}</p>
      </article>

      <article className="cartao">
        <h2>Por quanto tempo guardamos</h2>
        <ul>
          <li>
            <strong>Registro de predições e pedidos de revisão:</strong>{' '}
            <APreencher valor={P.retencao.predicoes} texto="a definir no documento de governança" />
          </li>
          <li>
            <strong>Contas de usuários:</strong>{' '}
            <APreencher valor={P.retencao.usuarios} texto="a definir no documento de governança" />
          </li>
        </ul>
      </article>

      <article className="cartao">
        <h2>Quem acessa</h2>
        <ul>
          {P.acesso.map((a) => (
            <li key={a.perfil}>
              <strong>{a.perfil}:</strong> {a.pode}
            </li>
          ))}
        </ul>
        <h3>Como protegemos</h3>
        <ul>
          {P.seguranca.map((s) => (
            <li key={s}>{s}</li>
          ))}
        </ul>
      </article>

      <article className="cartao">
        <h2>Seus direitos</h2>
        <p>
          O titular pode pedir a revisão de qualquer resultado gerado de forma automatizada (LGPD, art. 20). No
          sistema, isso é feito pelo botão <strong>“Solicitar revisão humana”</strong> na tela de resultado; o
          pedido fica registrado e é analisado pelo gestor.
        </p>
        <p>
          <strong>Controlador:</strong> <APreencher valor={P.controlador} texto="a definir" /> ·{' '}
          <strong>Encarregado (DPO):</strong> <APreencher valor={P.encarregado} texto="a definir" />
        </p>
      </article>
    </section>
  )
}
