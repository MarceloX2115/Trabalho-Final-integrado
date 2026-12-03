import { useEffect, useMemo, useState } from 'react'
import { Link } from 'react-router-dom'
import { api } from '../api/endpoints'
import { Alerta, Carregando, SeloFaixa, SeloRevisao } from '../components/Comuns'
import { rotuloAssunto } from '../conteudo/opcoes'
import { faixa, formatarDataHora, formatarPercentual, rotuloFator } from '../conteudo/rotulos'

const FILTROS_VAZIOS = { inicio: '', fim: '', usuarioId: '', faixa: '', comRevisao: '' }

// Tela de Auditoria (só gestor). Separei "filtros" (o que está nos campos) de "aplicados"
// (o que foi enviado), para a busca só acontecer quando clicar em Filtrar.
export default function Auditoria() {
  const [filtros, setFiltros] = useState(FILTROS_VAZIOS)
  const [aplicados, setAplicados] = useState(FILTROS_VAZIOS)
  const [usuarios, setUsuarios] = useState([])
  const [linhas, setLinhas] = useState([])
  const [carregando, setCarregando] = useState(true)
  const [erro, setErro] = useState(null)
  const [aviso, setAviso] = useState(null)
  const [aberta, setAberta] = useState(null)
  const [decidindo, setDecidindo] = useState(null)

  useEffect(() => {
    api.listarUsuarios().then(setUsuarios).catch(() => setUsuarios([]))
  }, [])

  useEffect(() => {
    let ativo = true
    setCarregando(true)
    setErro(null)
    api
      .auditoria(aplicados)
      .then((dados) => ativo && setLinhas(dados))
      .catch((e) => ativo && setErro(e))
      .finally(() => ativo && setCarregando(false))
    return () => {
      ativo = false
    }
  }, [aplicados])

  // Contagem por faixa calculada em cima da lista já filtrada
  const resumo = useMemo(() => {
    const contagem = { total: linhas.length, BAIXO: 0, MEDIO: 0, ALTO: 0, pendentes: 0 }
    linhas.forEach((l) => {
      contagem[l.predicao.faixaRisco] = (contagem[l.predicao.faixaRisco] || 0) + 1
      if (l.revisao?.status === 'PENDENTE') contagem.pendentes += 1
    })
    return contagem
  }, [linhas])

  const alterar = (campo) => (e) => setFiltros((f) => ({ ...f, [campo]: e.target.value }))

  const aplicar = (e) => {
    e.preventDefault()
    setAviso(null)
    if (filtros.inicio && filtros.fim && filtros.inicio > filtros.fim) {
      setAviso({ message: 'A data inicial não pode ser posterior à data final.' })
      return
    }
    setAplicados({ ...filtros })
  }

  const limpar = () => {
    setFiltros(FILTROS_VAZIOS)
    setAplicados(FILTROS_VAZIOS)
    setAviso(null)
  }

  // Gestor aprova ou rejeita o pedido de revisão. Atualizo só a linha alterada, sem recarregar tudo.
  const decidir = async (pedidoId, status) => {
    const verbo = status === 'APROVADO' ? 'aprovar' : 'rejeitar'
    if (!window.confirm(`Confirma ${verbo} o pedido de revisão nº ${pedidoId}?`)) return
    setDecidindo(pedidoId)
    setAviso(null)
    try {
      const atualizado = await api.decidirRevisao(pedidoId, status)
      setLinhas((ls) => ls.map((l) => (l.revisao?.id === pedidoId ? { ...l, revisao: atualizado } : l)))
    } catch (e) {
      setAviso(e)
    } finally {
      setDecidindo(null)
    }
  }

  return (
    <section>
      <header className="pagina-cabecalho">
        <div>
          <h1>Auditoria</h1>
          <p className="texto-suave">
            Histórico de todas as predições registradas, com filtros e pedidos de revisão humana.
          </p>
        </div>
      </header>

      <form className="cartao filtros" onSubmit={aplicar}>
        <label className="campo">
          <span>De</span>
          <input type="date" value={filtros.inicio} onChange={alterar('inicio')} />
        </label>
        <label className="campo">
          <span>Até</span>
          <input type="date" value={filtros.fim} onChange={alterar('fim')} />
        </label>
        <label className="campo">
          <span>Usuário</span>
          <select value={filtros.usuarioId} onChange={alterar('usuarioId')}>
            <option value="">Todos</option>
            {usuarios.map((u) => (
              <option key={u.id} value={u.id}>
                {u.nome} ({u.perfil === 'GESTOR' ? 'gestor' : 'operador'})
              </option>
            ))}
          </select>
        </label>
        <label className="campo">
          <span>Faixa de risco</span>
          <select value={filtros.faixa} onChange={alterar('faixa')}>
            <option value="">Todas</option>
            <option value="ALTO">Alto</option>
            <option value="MEDIO">Médio</option>
            <option value="BAIXO">Baixo</option>
          </select>
        </label>
        <label className="campo">
          <span>Revisão</span>
          <select value={filtros.comRevisao} onChange={alterar('comRevisao')}>
            <option value="">Todas</option>
            <option value="true">Com pedido de revisão</option>
            <option value="false">Sem pedido</option>
          </select>
        </label>
        <div className="filtros-acoes">
          <button type="button" className="botao botao-secundario" onClick={limpar}>
            Limpar
          </button>
          <button type="submit" className="botao botao-primario">
            Filtrar
          </button>
        </div>
      </form>

      <div className="resumo">
        <Indicador rotulo="Predições" valor={resumo.total} />
        <Indicador rotulo="Risco alto" valor={resumo.ALTO} classe="alto" />
        <Indicador rotulo="Risco médio" valor={resumo.MEDIO} classe="medio" />
        <Indicador rotulo="Risco baixo" valor={resumo.BAIXO} classe="baixo" />
        <Indicador rotulo="Revisões pendentes" valor={resumo.pendentes} classe="pendente" />
      </div>

      {aviso && <Alerta tipo={aviso.status === 409 ? 'aviso' : 'erro'}>{aviso.message}</Alerta>}
      {erro && <Alerta titulo={erro.status === 403 ? 'Acesso negado' : undefined}>{erro.message}</Alerta>}

      {carregando ? (
        <Carregando />
      ) : linhas.length === 0 ? (
        <div className="cartao vazio">
          <p>Nenhuma predição encontrada com esses filtros.</p>
        </div>
      ) : (
        <div className="cartao tabela-envoltorio">
          <table className="tabela">
            <thead>
              <tr>
                <th>Data/hora</th>
                <th>Usuário</th>
                <th>Demanda</th>
                <th>Faixa</th>
                <th>Prob.</th>
                <th>Modelo</th>
                <th>Revisão</th>
                <th aria-label="Ações" />
              </tr>
            </thead>
            <tbody>
              {linhas.map(({ predicao: p, assunto, uf, revisao }) => (
                <LinhaAuditoria
                  key={p.id}
                  p={p}
                  assunto={assunto}
                  uf={uf}
                  revisao={revisao}
                  aberta={aberta === p.id}
                  alternar={() => setAberta(aberta === p.id ? null : p.id)}
                  decidir={decidir}
                  decidindo={decidindo}
                />
              ))}
            </tbody>
          </table>
        </div>
      )}
    </section>
  )
}

function LinhaAuditoria({ p, assunto, uf, revisao, aberta, alternar, decidir, decidindo }) {
  return (
    <>
      <tr className={revisao?.status === 'PENDENTE' ? 'linha-destaque' : ''}>
        <td>{formatarDataHora(p.dataHora)}</td>
        <td>{p.usuarioNome}</td>
        <td>
          <Link to={`/demandas/${p.demandaId}/resultado?predicao=${p.id}`}>nº {p.demandaId}</Link>
          <div className="texto-suave">
            <span title={assunto}>{rotuloAssunto(assunto)}</span> · {uf}
          </div>
        </td>
        <td>
          <SeloFaixa codigo={p.faixaRisco} />
        </td>
        <td>{formatarPercentual(p.probabilidade)}</td>
        <td>{p.versaoModelo}</td>
        <td>
          <SeloRevisao status={revisao?.status} />
        </td>
        <td className="celula-acoes">
          <button type="button" className="botao botao-pequeno" onClick={alternar} aria-expanded={aberta}>
            {aberta ? 'Fechar' : 'Detalhes'}
          </button>
        </td>
      </tr>
      {aberta && (
        <tr className="linha-detalhe">
          <td colSpan={8}>
            <div className="detalhe-grade">
              <div>
                <h4>{faixa(p.faixaRisco).titulo}</h4>
                <p className="texto-suave">{p.resultadoDescricao}</p>
                <h4>Principais fatores</h4>
                <ul className="lista-compacta">
                  {(p.principaisFatores || []).map((f, i) => (
                    <li key={`${f.atributo}-${i}`}>
                      {rotuloFator(f.atributo)}: {Number(f.contribuicao) > 0 ? 'aumenta' : 'diminui'} o risco (
                      {Number(f.contribuicao).toLocaleString('pt-BR')})
                    </li>
                  ))}
                </ul>
              </div>
              <div>
                <h4>Pedido de revisão</h4>
                {revisao ? (
                  <>
                    <p>
                      <SeloRevisao status={revisao.status} /> nº {revisao.id} ·{' '}
                      {formatarDataHora(revisao.dataSolicitacao)} · {revisao.usuarioNome}
                    </p>
                    <blockquote className="motivo">{revisao.motivo}</blockquote>
                    {revisao.status === 'PENDENTE' && (
                      <div className="acoes acoes-esquerda">
                        <button
                          type="button"
                          className="botao botao-pequeno botao-primario"
                          onClick={() => decidir(revisao.id, 'APROVADO')}
                          disabled={decidindo === revisao.id}
                        >
                          Aprovar revisão
                        </button>
                        <button
                          type="button"
                          className="botao botao-pequeno botao-perigo"
                          onClick={() => decidir(revisao.id, 'REJEITADO')}
                          disabled={decidindo === revisao.id}
                        >
                          Rejeitar
                        </button>
                      </div>
                    )}
                  </>
                ) : (
                  <p className="texto-suave">Não houve pedido de revisão para esta predição.</p>
                )}
              </div>
            </div>
          </td>
        </tr>
      )}
    </>
  )
}

function Indicador({ rotulo, valor, classe = '' }) {
  return (
    <div className={`indicador indicador-${classe}`}>
      <span>{rotulo}</span>
      <strong>{valor}</strong>
    </div>
  )
}
