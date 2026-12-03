import { createContext, useCallback, useContext, useEffect, useMemo, useState } from 'react'
import { api } from '../api/endpoints'
import { EVENTO_SESSAO_EXPIRADA, lerSessao, limparSessao, salvarSessao } from '../api/cliente'

// Contexto de autenticação: qualquer tela consegue saber quem está logado e qual o perfil
// chamando useAuth(), sem eu precisar passar o usuário por props em todo lugar.
const AuthContext = createContext(null)

// Considero a sessão válida se tem token, usuário e ainda não passou da hora de expirar
function sessaoValida(sessao) {
  return sessao?.token && sessao?.usuario && (!sessao.expiraEm || sessao.expiraEm > Date.now())
}

export function AuthProvider({ children }) {
  const [sessao, setSessao] = useState(() => {
    const salva = lerSessao()
    if (sessaoValida(salva)) return salva
    limparSessao()
    return null
  })
  const [expirou, setExpirou] = useState(false)

  const sair = useCallback(() => {
    limparSessao()
    setSessao(null)
  }, [])

  const entrar = useCallback(async (email, senha) => {
    const resposta = await api.login(email, senha)
    // Guardo o momento exato em que o token expira (a API manda em segundos)
    const nova = {
      token: resposta.token,
      usuario: resposta.usuario,
      expiraEm: Date.now() + resposta.expiraEmSegundos * 1000,
    }
    salvarSessao(nova)
    setExpirou(false)
    setSessao(nova)
    return nova.usuario
  }, [])

  // Quando o cliente.js recebe um 401 ele dispara esse evento; aqui eu escuto e mando para o Login
  // mostrando o aviso "Sua sessão expirou"
  useEffect(() => {
    const aoExpirar = () => {
      setSessao(null)
      setExpirou(true)
    }
    window.addEventListener(EVENTO_SESSAO_EXPIRADA, aoExpirar)
    return () => window.removeEventListener(EVENTO_SESSAO_EXPIRADA, aoExpirar)
  }, [])

  // Também deslogo sozinho quando chega a hora de o token expirar, sem esperar dar 401
  useEffect(() => {
    if (!sessao?.expiraEm) return undefined
    const restante = sessao.expiraEm - Date.now()
    const timer = setTimeout(() => {
      sair()
      setExpirou(true)
    }, Math.max(restante, 0))
    return () => clearTimeout(timer)
  }, [sessao, sair])

  // Quando o app abre com uma sessão salva, chamo /usuarios/me só para confirmar que o token ainda vale.
  // Se não valer, a API devolve 401 e o fluxo acima já cuida do resto.
  useEffect(() => {
    if (sessao?.token) api.usuarioLogado().catch(() => {})
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [])

  const valor = useMemo(
    () => ({
      usuario: sessao?.usuario ?? null,
      autenticado: Boolean(sessao),
      isGestor: sessao?.usuario?.perfil === 'GESTOR',
      isOperador: sessao?.usuario?.perfil === 'OPERADOR',
      expirou,
      entrar,
      sair,
    }),
    [sessao, expirou, entrar, sair],
  )

  return <AuthContext.Provider value={valor}>{children}</AuthContext.Provider>
}

export function useAuth() {
  const contexto = useContext(AuthContext)
  if (!contexto) throw new Error('useAuth precisa estar dentro de <AuthProvider>')
  return contexto
}

// Cada perfil começa numa tela diferente: gestor na Auditoria, operador na Nova análise
export function telaInicial(perfil) {
  return perfil === 'GESTOR' ? '/auditoria' : '/predicao'
}
