import { Link, useLocation } from 'react-router-dom'
import { telaInicial, useAuth } from '../auth/AuthContext'

// Página mostrada quando alguém tenta abrir uma tela que não é do seu perfil
export function AcessoNegado() {
  const { usuario } = useAuth()
  const local = useLocation()
  return (
    <section className="cartao vazio pagina-aviso">
      <span className="aviso-codigo">403</span>
      <h1>Acesso negado</h1>
      <p>
        O seu perfil ({usuario?.perfil === 'GESTOR' ? 'gestor/auditor' : 'operador'}) não tem permissão para abrir
        {local.state?.de ? <> <code>{local.state.de}</code></> : ' esta página'}.
      </p>
      <p className="texto-suave">
        Esconder a página no menu é só conforto: mesmo chamando a API diretamente, o servidor confere o perfil no
        token e responde 403.
      </p>
      <Link className="botao botao-primario" to={telaInicial(usuario?.perfil)}>
        Ir para a minha tela inicial
      </Link>
    </section>
  )
}

export function NaoEncontrada() {
  const { usuario } = useAuth()
  return (
    <section className="cartao vazio pagina-aviso">
      <span className="aviso-codigo">404</span>
      <h1>Página não encontrada</h1>
      <Link className="botao botao-primario" to={usuario ? telaInicial(usuario.perfil) : '/login'}>
        Voltar
      </Link>
    </section>
  )
}
