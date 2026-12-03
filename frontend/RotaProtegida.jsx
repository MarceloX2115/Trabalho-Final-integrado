import { Navigate, useLocation } from 'react-router-dom'
import { useAuth } from './AuthContext'

// Componente que envolve as rotas que exigem login e, opcionalmente, um perfil específico.
// Importante: isso aqui é só conforto de navegação. Qualquer um pode chamar a API direto,
// então quem bloqueia de verdade é o back-end, que confere o perfil dentro do token e responde 403.
export default function RotaProtegida({ perfis, children }) {
  const { autenticado, usuario } = useAuth()
  const local = useLocation()

  // Sem login: mando para o Login e guardo a página que a pessoa tentou abrir
  if (!autenticado) {
    return <Navigate to="/login" replace state={{ de: local.pathname }} />
  }
  // Logado, mas com o perfil errado (ex.: operador abrindo /auditoria pela barra de endereço)
  if (perfis && !perfis.includes(usuario.perfil)) {
    return <Navigate to="/acesso-negado" replace state={{ de: local.pathname }} />
  }
  return children
}
