import { NavLink, Outlet, useNavigate } from 'react-router-dom'
import { useAuth } from '../auth/AuthContext'

// Estrutura comum das telas logadas: cabeçalho com menu, conteúdo (Outlet) e rodapé.
// O menu muda conforme o perfil.
export default function Layout() {
  const { usuario, isGestor, isOperador, sair } = useAuth()
  const navegar = useNavigate()

  const aoSair = () => {
    sair()
    navegar('/login', { replace: true })
  }

  return (
    <div className="app">
      <header className="topo">
        <div className="topo-conteudo">
          <div className="marca">
            <span className="marca-icone" aria-hidden="true">N</span>
            <div>
              <strong>NIP · Apoio à decisão</strong>
              <small>Reclamações contra planos de saúde</small>
            </div>
          </div>

          <nav className="menu" aria-label="Menu principal">
            {isOperador && <NavLink to="/predicao">Nova análise</NavLink>}
            {isOperador && <NavLink to="/minhas-analises">Minhas análises</NavLink>}
            {/* A Auditoria nem aparece para o operador. Se ele tentar pelo endereço, o back-end bloqueia com 403 */}
            {isGestor && <NavLink to="/auditoria">Auditoria</NavLink>}
            <NavLink to="/transparencia">Transparência</NavLink>
            <NavLink to="/privacidade">Privacidade</NavLink>
          </nav>

          <div className="usuario">
            <div>
              <strong>{usuario?.nome}</strong>
              <small>{isGestor ? 'Gestor/auditor' : 'Operador'}</small>
            </div>
            <button type="button" className="botao botao-fantasma" onClick={aoSair}>
              Sair
            </button>
          </div>
        </div>
      </header>

      <main className="conteudo">
        <Outlet />
      </main>

      <footer className="rodape">
        Sistema de apoio à decisão. Os resultados não substituem a análise humana.
      </footer>
    </div>
  )
}
