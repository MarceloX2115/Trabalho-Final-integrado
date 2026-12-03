import { useCallback, useEffect, useState } from 'react'
import { Link, useLocation, useParams, useSearchParams } from 'react-router-dom'
import { api } from '../api/endpoints'
import { useAuth } from '../auth/AuthContext'
import {
  Alerta,
  AvisoApoioDecisao,
  Carregando,
  ListaFatores,
  SeloFaixa,
  SeloRevisao,
} from '../components/Comuns'
import { rotuloAssunto } from '../conteudo/opcoes'
import { faixa, formatarData, formatarDataHora, formatarPercentual } from '../conteudo/rotulos'

// Tela de Resultado. Pego o id da demanda pela URL e busco a demanda e as predições na API,
// assim a tela funciona mesmo se a pessoa der F5 ou abrir o link vindo da Auditoria.
export default function Resultado() {
  const { id: demandaId } = useParams()
  const [busca] = useSearchParams()
  const local = useLocation()
  const { isOperador, isGestor } = useAuth()

  const [demanda, setDemanda] = useState(null)
  const [predicoes, setPredicoes] = useState([])
  const [revisoes, setRevisoes] = useState([])
  const [carregando, setCarregando] = useState(true)
  const [erro, setErro] = useState(null)

  // ?predicao=12 escolhe qual análise mostrar; sem isso mostro a mais recente
  const idEscolhido = Number(busca.get('predicao')) || null
  const predicao = predicoes.find((p) => p.id === idEscolhido) || predicoes[0] || local.state?.predicao || null

  const carregarRevisoes = useCallback(async (predicaoId) => {
    try {
      setRevisoes(await api.revisoesDaPredicao(predicaoId))
    } catch {
      setRevisoes([])
    }
  }, [])

  useEffect(() => {
    let ativo = true
    setCarregando(true)
    setErro(null)
    Promise.all([api.buscarDemanda(demandaId), api.predicoesDaDemanda(demandaId)])
      .then(([d, p]) => {
        if (!ativo) return
        setDemanda(d)
        setPredicoes(p)
      })
      .catch((e) => ativo && setErro(e))
      .finally(() => ativo && setCarregando(false))
    return () => {
      ativo = false
    }
  }, [demandaId])

  useEffect(() => {
    if (predicao?.id) carregarRevisoes(predicao.id)
  }, [predicao?.id, carregarRevisoes])

  if (carregando) return <Carregando texto="Carregando resultado…" />
  if (erro) {
    return (
      <section>
        <Alerta titulo={erro.status === 403 ? 'Acesso negado' : 'Não foi possível carregar o resultado'}>
          {erro.message}
        </Alerta>
        <Link className="botao botao-secundario" to={isGestor ? '/auditoria' : '/minhas-analises'}>
          Voltar
        </Link>
      </section>
    )
  }
  if (!predicao) {
    return (
      <section>
        <Alerta tipo="aviso" titulo="Esta demanda ainda não tem predição.">
          Gere uma análise para ver a faixa de risco.
        </Alerta>
        <Link className="botao botao-secundario" to="/minhas-analises">
          Voltar para minhas análises
        </Link>
      </section>
    )
  }

  const f = faixa(predicao.faixaRisco)
  // Se já tem pedido pendente, escondo o botão (o back-end também recusa com 409)
  const pendente = revisoes.find((r) => r.status === 'PENDENTE')

  return (
    <section>
      <header className="pagina-cabecalho">
        <div>
          <h1>Resultado da análise</h1>
          <p className="texto-suave">
            Demanda nº {predicao.demandaId} · analisada em {formatarDataHora(predicao.dataHora)} por{' '}
            {predicao.usuarioNome}
          </p>
        </div>
        {isOperador && (
          <Link className="botao botao-secundario" to="/predicao">
            Nova análise
          </Link>
        )}
      </header>

      <div className="resultado-grade">
        <div className="coluna">
          <article className={`cartao faixa-cartao faixa-${f.classe}`} aria-live="polite">
            <span className="faixa-rotulo">Risco de não ser resolvida na mediação</span>
            <h2>{f.titulo}</h2>
            <p className="faixa-frase">{f.frase}</p>
            {f.orientacao && <p className="faixa-orientacao">{f.orientacao}</p>}
            <MedidorFaixa codigo={predicao.faixaRisco} />
          </article>

          <AvisoApoioDecisao texto={predicao.aviso} />

          <article className="cartao">
            <h3>Principais fatores</h3>
            <p className="texto-suave">
              O que mais pesou nesta estimativa, do mais forte para o mais fraco.
            </p>
            {/* Os fatores vêm da explicação local que o modelo calcula para cada predição */}
            <ListaFatores fatores={predicao.principaisFatores} />
          </article>
        </div>

        <div className="coluna">
          <article className="cartao">
            <h3>Revisão humana</h3>
            <p className="texto-suave">
              Se o resultado não parecer adequado ao caso, peça que uma pessoa revise a análise. A predição
              original fica preservada (LGPD, art. 20).
            </p>
            {revisoes.length > 0 && (
              <ul className="lista-revisoes">
                {revisoes.map((r) => (
                  <li key={r.id}>
                    <SeloRevisao status={r.status} />
                    <span className="texto-suave">
                      {formatarDataHora(r.dataSolicitacao)} · {r.usuarioNome}
                    </span>
                    <p>{r.motivo}</p>
                  </li>
                ))}
              </ul>
            )}
            {isOperador && !pendente && (
              <FormularioRevisao predicaoId={predicao.id} aoCriar={() => carregarRevisoes(predicao.id)} />
            )}
            {isOperador && pendente && (
              <p className="texto-suave">Já existe um pedido pendente. O gestor verá o pedido na Auditoria.</p>
            )}
          </article>

          <article className="cartao">
            <h3>Dados analisados</h3>
            {demanda && (
              <dl className="dados">
                <dt>Assunto</dt>
                <dd title={demanda.assunto}>{rotuloAssunto(demanda.assunto)}</dd>
                <dt>Natureza da NIP</dt>
                <dd>{demanda.naturezaNip}</dd>
                <dt>Tipo de plano</dt>
                <dd>{demanda.tipoPlano}</dd>
                <dt>Operadora (registro ANS)</dt>
                <dd>{demanda.registroOperadora}</dd>
                <dt>UF</dt>
                <dd>{demanda.uf}</dd>
                <dt>Data de abertura</dt>
                <dd>{formatarData(demanda.dataAbertura)}</dd>
                <dt>Forma de contato com a ANS</dt>
                <dd>{demanda.formaContatoAns || '—'}</dd>
                <dt>UF do local de atendimento</dt>
                <dd>{demanda.ufLocalAtendimento || '—'}</dd>
                <dt>Modalidade da operadora</dt>
                <dd>{demanda.modalidadeOperadora || '—'}</dd>
                <dt>Época de adesão ao plano</dt>
                <dd>{demanda.epocaAdesaoPlano || '—'}</dd>
                <dt>Tipos de coberturas contratadas</dt>
                <dd>{demanda.tiposCoberturasContratadas || '—'}</dd>
              </dl>
            )}
            <details className="detalhes-tecnicos">
              <summary>Detalhes técnicos</summary>
              <dl className="dados">
                <dt>Probabilidade estimada</dt>
                <dd>{formatarPercentual(predicao.probabilidade)}</dd>
                <dt>Versão do modelo</dt>
                <dd>{predicao.versaoModelo}</dd>
                <dt>Nº da predição</dt>
                <dd>{predicao.id}</dd>
              </dl>
            </details>
          </article>

          {predicoes.length > 1 && (
            <article className="cartao">
              <h3>Outras análises desta demanda</h3>
              <ul className="lista-simples">
                {predicoes.map((p) => (
                  <li key={p.id} className={p.id === predicao.id ? 'atual' : ''}>
                    <Link to={`/demandas/${demandaId}/resultado?predicao=${p.id}`}>
                      {formatarDataHora(p.dataHora)}
                    </Link>
                    <SeloFaixa codigo={p.faixaRisco} />
                  </li>
                ))}
              </ul>
            </article>
          )}
        </div>
      </div>
    </section>
  )
}

// Barra com as três faixas, destacando a atual. Ajuda a ler o resultado de relance.
function MedidorFaixa({ codigo }) {
  const ordem = ['BAIXO', 'MEDIO', 'ALTO']
  return (
    <div className="medidor" aria-hidden="true">
      {ordem.map((c) => (
        <span key={c} className={`medidor-seg medidor-${faixa(c).classe} ${c === codigo ? 'ativo' : ''}`}>
          {faixa(c).titulo.replace('Risco ', '')}
        </span>
      ))}
    </div>
  )
}

// Formulário do pedido de revisão. O motivo é obrigatório porque a coluna motivo
// da tabela pedido_revisao é NOT NULL, e o gestor precisa saber por que o pedido foi feito.
function FormularioRevisao({ predicaoId, aoCriar }) {
  const [aberto, setAberto] = useState(false)
  const [motivo, setMotivo] = useState('')
  const [erro, setErro] = useState(null)
  const [enviando, setEnviando] = useState(false)
  const [sucesso, setSucesso] = useState(false)

  if (!aberto) {
    return (
      <>
        {sucesso && <Alerta tipo="sucesso">Pedido de revisão registrado. O gestor será responsável pela análise.</Alerta>}
        <button type="button" className="botao botao-primario botao-bloco" onClick={() => setAberto(true)}>
          Solicitar revisão humana
        </button>
      </>
    )
  }

  const aoEnviar = async (evento) => {
    evento.preventDefault()
    setErro(null)
    const texto = motivo.trim()
    if (texto.length < 10) {
      setErro({ message: 'Descreva o motivo com pelo menos 10 caracteres.' })
      return
    }
    setEnviando(true)
    try {
      await api.solicitarRevisao(predicaoId, texto)
      setSucesso(true)
      setAberto(false)
      setMotivo('')
      aoCriar()
    } catch (e) {
      setErro(e)
    } finally {
      setEnviando(false)
    }
  }

  return (
    <form onSubmit={aoEnviar} className="form-revisao" noValidate>
      {erro && <Alerta campos={erro.campos}>{erro.message}</Alerta>}
      <label className="campo">
        <span>Motivo do pedido</span>
        <textarea
          rows={4}
          maxLength={1000}
          value={motivo}
          onChange={(e) => setMotivo(e.target.value)}
          placeholder="Ex.: a operadora já respondeu ao beneficiário e o risco alto parece não refletir o caso."
          autoFocus
        />
        <small>{motivo.trim().length}/1000 · mínimo de 10 caracteres</small>
      </label>
      <div className="acoes">
        <button type="button" className="botao botao-secundario" onClick={() => setAberto(false)} disabled={enviando}>
          Cancelar
        </button>
        <button type="submit" className="botao botao-primario" disabled={enviando}>
          {enviando ? 'Enviando…' : 'Enviar pedido'}
        </button>
      </div>
    </form>
  )
}
