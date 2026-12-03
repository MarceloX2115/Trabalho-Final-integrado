import { useEffect, useState } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import { api } from '../api/endpoints'
import { useAuth } from '../auth/AuthContext'
import { Alerta, Carregando, SeloFaixa } from '../components/Comuns'
import { rotuloAssunto } from '../conteudo/opcoes'
import { formatarData, formatarDataHora } from '../conteudo/rotulos'

// Lista das demandas do operador logado, com a última faixa de cada uma.
// É aqui que aparecem as operações de consulta e exclusão do CRUD.
export default function MinhasAnalises() {
  const { usuario } = useAuth()
  const navegar = useNavigate()
  const [demandas, setDemandas] = useState([])
  const [ultimaPorDemanda, setUltimaPorDemanda] = useState({})
  const [carregando, setCarregando] = useState(true)
  const [erro, setErro] = useState(null)
  const [aviso, setAviso] = useState(null)
  const [ocupado, setOcupado] = useState(null)

  const carregar = async () => {
    setCarregando(true)
    setErro(null)
    try {
      const [listaDemandas, minhasPredicoes] = await Promise.all([
        api.listarDemandas(),
        api.predicoesDoUsuario(usuario.id),
      ])
      // A API já devolve as predições da mais recente para a mais antiga,
      // então a primeira que aparece de cada demanda é a última análise dela
      const mapa = {}
      minhasPredicoes.forEach((p) => {
        if (!mapa[p.demandaId]) mapa[p.demandaId] = p
      })
      setDemandas(listaDemandas)
      setUltimaPorDemanda(mapa)
    } catch (e) {
      setErro(e)
    } finally {
      setCarregando(false)
    }
  }

  useEffect(() => {
    carregar()
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [])

  const gerar = async (demandaId) => {
    setOcupado(demandaId)
    setAviso(null)
    try {
      const p = await api.gerarPredicao(demandaId)
      navegar(`/demandas/${demandaId}/resultado?predicao=${p.id}`)
    } catch (e) {
      setAviso(e)
    } finally {
      setOcupado(null)
    }
  }

  const excluir = async (demandaId) => {
    if (!window.confirm(`Excluir a demanda nº ${demandaId}? Esta ação não pode ser desfeita.`)) return
    setOcupado(demandaId)
    setAviso(null)
    try {
      await api.excluirDemanda(demandaId)
      setDemandas((lista) => lista.filter((d) => d.id !== demandaId))
    } catch (e) {
      // A API responde 409 se a demanda já tem predição: o histórico não pode ser apagado.
      // Mostro a mensagem que vem do back-end como aviso.
      setAviso(e)
    } finally {
      setOcupado(null)
    }
  }

  return (
    <section>
      <header className="pagina-cabecalho">
        <div>
          <h1>Minhas análises</h1>
          <p className="texto-suave">Demandas que você cadastrou e a última faixa de risco de cada uma.</p>
        </div>
        <Link className="botao botao-primario" to="/predicao">
          Nova análise
        </Link>
      </header>

      {aviso && <Alerta tipo={aviso.status === 409 ? 'aviso' : 'erro'}>{aviso.message}</Alerta>}
      {erro && <Alerta>{erro.message}</Alerta>}

      {carregando ? (
        <Carregando />
      ) : demandas.length === 0 ? (
        <div className="cartao vazio">
          <p>Você ainda não cadastrou demandas.</p>
          <Link className="botao botao-primario" to="/predicao">
            Fazer a primeira análise
          </Link>
        </div>
      ) : (
        <div className="cartao tabela-envoltorio">
          <table className="tabela">
            <thead>
              <tr>
                <th>Nº</th>
                <th>Assunto</th>
                <th>UF</th>
                <th>Abertura</th>
                <th>Última análise</th>
                <th>Faixa</th>
                <th aria-label="Ações" />
              </tr>
            </thead>
            <tbody>
              {demandas.map((d) => {
                const ultima = ultimaPorDemanda[d.id]
                return (
                  <tr key={d.id}>
                    <td>{d.id}</td>
                    <td title={d.assunto}>{rotuloAssunto(d.assunto)}</td>
                    <td>{d.uf}</td>
                    <td>{formatarData(d.dataAbertura)}</td>
                    <td>{ultima ? formatarDataHora(ultima.dataHora) : '—'}</td>
                    <td>{ultima ? <SeloFaixa codigo={ultima.faixaRisco} /> : <span className="texto-suave">sem análise</span>}</td>
                    <td className="celula-acoes">
                      {ultima ? (
                        <Link className="botao botao-pequeno" to={`/demandas/${d.id}/resultado?predicao=${ultima.id}`}>
                          Ver resultado
                        </Link>
                      ) : (
                        <>
                          <button
                            type="button"
                            className="botao botao-pequeno botao-primario"
                            onClick={() => gerar(d.id)}
                            disabled={ocupado === d.id}
                          >
                            Analisar
                          </button>
                          <button
                            type="button"
                            className="botao botao-pequeno botao-perigo"
                            onClick={() => excluir(d.id)}
                            disabled={ocupado === d.id}
                          >
                            Excluir
                          </button>
                        </>
                      )}
                    </td>
                  </tr>
                )
              })}
            </tbody>
          </table>
        </div>
      )}
    </section>
  )
}
