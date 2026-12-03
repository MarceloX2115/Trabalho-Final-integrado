import { Navigate, Route, Routes } from 'react-router-dom'
import { telaInicial, useAuth } from './auth/AuthContext'
import RotaProtegida from './auth/RotaProtegida'
import Layout from './components/Layout'
import Auditoria from './pages/Auditoria'
import { AcessoNegado, NaoEncontrada } from './pages/Avisos'
import Login from './pages/Login'
import MinhasAnalises from './pages/MinhasAnalises'
import Predicao from './pages/Predicao'
import Privacidade from './pages/Privacidade'
import Resultado from './pages/Resultado'
import Transparencia from './pages/Transparencia'

// Mapa de rotas do sistema. Todas as telas, menos o Login, ficam dentro do Layout e exigem login.
// As rotas com perfis={[...]} também exigem o perfil certo.
export default function App() {
  const { autenticado, usuario } = useAuth()

  return (
    <Routes>
      <Route path="/login" element={<Login />} />

      <Route
        element={
          <RotaProtegida>
            <Layout />
          </RotaProtegida>
        }
      >
        {/* Operador */}
        <Route path="/predicao" element={<RotaProtegida perfis={['OPERADOR']}><Predicao /></RotaProtegida>} />
        <Route path="/minhas-analises" element={<RotaProtegida perfis={['OPERADOR']}><MinhasAnalises /></RotaProtegida>} />

        {/* Resultado: operador vê só as próprias demandas e gestor vê qualquer uma (quem confere é o back-end) */}
        <Route path="/demandas/:id/resultado" element={<Resultado />} />

        {/* Gestor/auditor */}
        <Route path="/auditoria" element={<RotaProtegida perfis={['GESTOR']}><Auditoria /></RotaProtegida>} />

        {/* Todos */}
        <Route path="/transparencia" element={<Transparencia />} />
        <Route path="/privacidade" element={<Privacidade />} />
        <Route path="/acesso-negado" element={<AcessoNegado />} />
        <Route path="*" element={<NaoEncontrada />} />
      </Route>

      <Route
        path="/"
        element={<Navigate to={autenticado ? telaInicial(usuario.perfil) : '/login'} replace />}
      />
    </Routes>
  )
}
