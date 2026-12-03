import { useState } from 'react'
import { Navigate, useLocation, useNavigate } from 'react-router-dom'
import { telaInicial, useAuth } from '../auth/AuthContext'
import { Alerta } from '../components/Comuns'

export default function Login() {
  const { autenticado, usuario, entrar, expirou } = useAuth()
  const navegar = useNavigate()
  const local = useLocation()
  const [email, setEmail] = useState('')
  const [senha, setSenha] = useState('')
  const [erro, setErro] = useState(null)
  const [enviando, setEnviando] = useState(false)

  // Quem já está logado não precisa ver o Login
  if (autenticado) return <Navigate to={telaInicial(usuario.perfil)} replace />

  const aoEnviar = async (evento) => {
    evento.preventDefault()
    setErro(null)
    if (!email.trim() || !senha) {
      setErro({ mensagem: 'Informe e-mail e senha.' })
      return
    }
    setEnviando(true)
    try {
      const logado = await entrar(email.trim(), senha)
      // Se a pessoa tentou abrir uma página antes de logar, volto para ela,
      // desde que seja uma página do perfil dela
      const destino = local.state?.de
      const paginasDoOperador = ['/predicao', '/minhas-analises']
      const podeIrProDestino =
        destino &&
        destino !== '/acesso-negado' &&
        !(destino.startsWith('/auditoria') && logado.perfil !== 'GESTOR') &&
        !(paginasDoOperador.includes(destino) && logado.perfil !== 'OPERADOR')
      navegar(podeIrProDestino ? destino : telaInicial(logado.perfil), { replace: true })
    } catch (e) {
      setErro(e)
    } finally {
      setEnviando(false)
    }
  }

  return (
    <div className="login-pagina">
      <div className="login-cartao">
        <div className="marca marca-grande">
          <span className="marca-icone" aria-hidden="true">N</span>
          <div>
            <strong>NIP · Apoio à decisão</strong>
            <small>Reclamações contra planos de saúde</small>
          </div>
        </div>

        <h1>Entrar</h1>
        <p className="texto-suave">Use o e-mail e a senha cadastrados para o seu perfil.</p>

        {expirou && !erro && <Alerta tipo="aviso">Sua sessão expirou. Entre novamente.</Alerta>}
        {erro && <Alerta campos={erro.campos}>{erro.message || erro.mensagem}</Alerta>}

        <form onSubmit={aoEnviar} noValidate>
          <label className="campo">
            <span>E-mail</span>
            <input
              type="email"
              autoComplete="username"
              value={email}
              onChange={(e) => setEmail(e.target.value)}
              placeholder="nome@exemplo.com"
              autoFocus
            />
          </label>
          <label className="campo">
            <span>Senha</span>
            <input
              type="password"
              autoComplete="current-password"
              value={senha}
              onChange={(e) => setSenha(e.target.value)}
            />
          </label>
          <button type="submit" className="botao botao-primario botao-bloco" disabled={enviando}>
            {enviando ? 'Entrando…' : 'Entrar'}
          </button>
        </form>

        <p className="login-perfis">
          Perfis: <strong>Operador</strong> (cadastra e analisa demandas) e <strong>Gestor/auditor</strong>{' '}
          (histórico, auditoria e revisões).
        </p>
      </div>
    </div>
  )
}
