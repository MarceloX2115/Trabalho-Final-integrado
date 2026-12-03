import { useState } from 'react'
import { useNavigate } from 'react-router-dom'
import { api } from '../api/endpoints'
import { Alerta } from '../components/Comuns'
import {
  EPOCAS_ADESAO_PLANO,
  FORMAS_CONTATO_ANS,
  GRUPOS_ASSUNTO,
  hojeISO,
  MODALIDADES_OPERADORA,
  NATUREZAS_NIP,
  TIPOS_COBERTURAS,
  TIPOS_PLANO,
  UFS,
  validarDemanda,
} from '../conteudo/opcoes'

const VAZIO = {
  assunto: '',
  naturezaNip: '',
  tipoPlano: '',
  registroOperadora: '',
  uf: '',
  dataAbertura: '',
  formaContatoAns: '',
  modalidadeOperadora: '',
  epocaAdesaoPlano: '',
  tiposCoberturasContratadas: '',
  ufLocalAtendimento: '',
}

// Tela de Predição: formulário da demanda. O fluxo tem dois passos na API:
// 1) POST /demandas grava a demanda  2) POST /demandas/{id}/predicoes gera a predição.
// Depois disso eu levo o usuário para a tela de Resultado.
export default function Predicao() {
  const navegar = useNavigate()
  const [dados, setDados] = useState(VAZIO)
  const [erros, setErros] = useState({})
  const [tocados, setTocados] = useState({})
  const [erroGeral, setErroGeral] = useState(null)
  const [enviando, setEnviando] = useState(false)
  // Se a demanda já foi gravada mas o serviço do modelo falhou (503/502), guardo o id dela
  // para tentar de novo sem cadastrar outra demanda
  const [demandaPendente, setDemandaPendente] = useState(null)

  // Já limpo a entrada enquanto a pessoa digita: UF sempre maiúscula e registro só com números
  const alterar = (campo) => (evento) => {
    let valor = evento.target.value
    if (campo === 'uf' || campo === 'ufLocalAtendimento') valor = valor.toUpperCase().slice(0, 2)
    if (campo === 'registroOperadora') valor = valor.replace(/\D/g, '').slice(0, 6)
    const novos = { ...dados, [campo]: valor }
    setDados(novos)
    if (tocados[campo]) setErros(validarDemanda(novos))
  }

  // Só começo a mostrar o erro de um campo depois que a pessoa sai dele (onBlur),
  // para não aparecer vermelho logo na primeira letra
  const sair = (campo) => () => {
    setTocados((t) => ({ ...t, [campo]: true }))
    setErros(validarDemanda(dados))
  }

  const preverEIr = async (demandaId) => {
    const predicao = await api.gerarPredicao(demandaId)
    navegar(`/demandas/${demandaId}/resultado?predicao=${predicao.id}`, { state: { predicao } })
  }

  const aoEnviar = async (evento) => {
    evento.preventDefault()
    setErroGeral(null)
    const encontrados = validarDemanda(dados)
    setErros(encontrados)
    setTocados(Object.fromEntries(Object.keys(VAZIO).map((c) => [c, true])))
    if (Object.keys(encontrados).length > 0) {
      setErroGeral({ message: 'Corrija os campos destacados antes de enviar.' })
      return
    }

    setEnviando(true)
    try {
      const corpo = {
        ...dados,
        assunto: dados.assunto.trim(),
        tipoPlano: dados.tipoPlano.trim(),
        uf: dados.uf.trim().toUpperCase(),
        formaContatoAns: dados.formaContatoAns.trim(),
        modalidadeOperadora: dados.modalidadeOperadora.trim() || null,
        epocaAdesaoPlano: dados.epocaAdesaoPlano.trim() || null,
        tiposCoberturasContratadas: dados.tiposCoberturasContratadas.trim() || null,
        ufLocalAtendimento: dados.ufLocalAtendimento.trim().toUpperCase() || null,
      }
      let demandaId = demandaPendente
      if (demandaId) {
        // A demanda já existe (o modelo falhou na tentativa anterior): só atualizo com PUT,
        // assim não fica uma demanda duplicada e sem predição no banco
        await api.atualizarDemanda(demandaId, corpo)
      } else {
        const demanda = await api.criarDemanda(corpo)
        demandaId = demanda.id
        setDemandaPendente(demandaId)
      }
      await preverEIr(demandaId)
    } catch (e) {
      // Se a API recusar os dados (400), mostro cada mensagem embaixo do campo correspondente
      if (e.status === 400 && e.campos?.length) setErros(e.errosPorCampo)
      setErroGeral(e)
    } finally {
      setEnviando(false)
    }
  }

  const mostrarErro = (campo) => (tocados[campo] ? erros[campo] : undefined)

  return (
    <section>
      <header className="pagina-cabecalho">
        <div>
          <h1>Nova análise</h1>
          <p className="texto-suave">
            Informe os dados da demanda como foram registrados. O sistema estima o risco de ela não ser
            resolvida na mediação.
          </p>
        </div>
      </header>

      {erroGeral && (
        <Alerta
          titulo={erroGeral.status === 400 ? 'A API recusou os dados' : undefined}
          campos={erroGeral.status === 400 ? erroGeral.campos : undefined}
        >
          {erroGeral.message}
          {demandaPendente && (erroGeral.status === 503 || erroGeral.status === 502) && (
            <> A demanda já foi gravada; clique em “Analisar risco” para tentar a predição de novo.</>
          )}
        </Alerta>
      )}

      <form className="cartao formulario" onSubmit={aoEnviar} noValidate>
        <div className="grade-2">
          <Campo rotulo="Assunto" erro={mostrarErro('assunto')} ajuda="Classificação da ANS para a reclamação" largo>
            {/* Mostro só a última parte do assunto, agrupada pela categoria; o valor enviado é o texto completo */}
            <select value={dados.assunto} onChange={alterar('assunto')} onBlur={sair('assunto')}>
              <option value="">Selecione…</option>
              {GRUPOS_ASSUNTO.map((g) => (
                <optgroup key={g.grupo} label={g.grupo}>
                  {g.opcoes.map((o) => (
                    <option key={o.valor} value={o.valor}>
                      {o.rotulo}
                    </option>
                  ))}
                </optgroup>
              ))}
            </select>
          </Campo>

          <Campo rotulo="Natureza da NIP" erro={mostrarErro('naturezaNip')}>
            <select value={dados.naturezaNip} onChange={alterar('naturezaNip')} onBlur={sair('naturezaNip')}>
              <option value="">Selecione…</option>
              {NATUREZAS_NIP.map((n) => (
                <option key={n} value={n}>
                  {n}
                </option>
              ))}
            </select>
          </Campo>

          <Campo rotulo="Tipo de plano" erro={mostrarErro('tipoPlano')}>
            <ListaDeOpcoes
              valor={dados.tipoPlano}
              opcoes={TIPOS_PLANO}
              aoMudar={alterar('tipoPlano')}
              aoSair={sair('tipoPlano')}
            />
          </Campo>

          <Campo rotulo="Registro ANS da operadora" erro={mostrarErro('registroOperadora')} ajuda="6 dígitos">
            <input
              inputMode="numeric"
              value={dados.registroOperadora}
              onChange={alterar('registroOperadora')}
              onBlur={sair('registroOperadora')}
              placeholder="Ex.: 326305"
            />
          </Campo>

          <Campo rotulo="UF" erro={mostrarErro('uf')} ajuda="Sigla do estado">
            {/* UF é texto com sugestões (e não um select) para dar para mostrar a validação na demonstração */}
            <input
              list="lista-ufs"
              value={dados.uf}
              onChange={alterar('uf')}
              onBlur={sair('uf')}
              placeholder="Ex.: PI"
              autoComplete="off"
            />
            <datalist id="lista-ufs">
              {UFS.map((u) => (
                <option key={u} value={u} />
              ))}
            </datalist>
          </Campo>

          <Campo rotulo="Data de abertura" erro={mostrarErro('dataAbertura')} ajuda="Não pode ser futura">
            <input
              type="date"
              value={dados.dataAbertura}
              max={hojeISO()}
              onChange={alterar('dataAbertura')}
              onBlur={sair('dataAbertura')}
            />
          </Campo>

          <Campo rotulo="Forma de contato com a ANS" erro={mostrarErro('formaContatoAns')}>
            <ListaDeOpcoes
              valor={dados.formaContatoAns}
              opcoes={FORMAS_CONTATO_ANS}
              aoMudar={alterar('formaContatoAns')}
              aoSair={sair('formaContatoAns')}
            />
          </Campo>

          <Campo
            rotulo="UF do local de atendimento"
            erro={mostrarErro('ufLocalAtendimento')}
            ajuda="Opcional · sigla do estado"
          >
            <input
              list="lista-ufs"
              value={dados.ufLocalAtendimento}
              onChange={alterar('ufLocalAtendimento')}
              onBlur={sair('ufLocalAtendimento')}
              placeholder="Ex.: PI"
              autoComplete="off"
            />
          </Campo>

          <Campo rotulo="Modalidade da operadora" erro={mostrarErro('modalidadeOperadora')} ajuda="Opcional">
            <ListaDeOpcoes
              valor={dados.modalidadeOperadora}
              opcoes={MODALIDADES_OPERADORA}
              aoMudar={alterar('modalidadeOperadora')}
              aoSair={sair('modalidadeOperadora')}
              opcional
            />
          </Campo>

          <Campo rotulo="Época de adesão ao plano" erro={mostrarErro('epocaAdesaoPlano')} ajuda="Opcional">
            <ListaDeOpcoes
              valor={dados.epocaAdesaoPlano}
              opcoes={EPOCAS_ADESAO_PLANO}
              aoMudar={alterar('epocaAdesaoPlano')}
              aoSair={sair('epocaAdesaoPlano')}
              opcional
            />
          </Campo>

          <Campo
            rotulo="Tipos de coberturas contratadas"
            erro={mostrarErro('tiposCoberturasContratadas')}
            ajuda="Opcional"
            largo
          >
            <ListaDeOpcoes
              valor={dados.tiposCoberturasContratadas}
              opcoes={TIPOS_COBERTURAS}
              aoMudar={alterar('tiposCoberturasContratadas')}
              aoSair={sair('tiposCoberturasContratadas')}
              opcional
            />
          </Campo>
        </div>

        <p className="nota-privacidade">
          Não informe nome, CPF ou contato do beneficiário. Para o modelo, a data é usada apenas como mês.
        </p>

        <div className="acoes">
          <button
            type="button"
            className="botao botao-secundario"
            onClick={() => {
              setDados(VAZIO)
              setErros({})
              setTocados({})
              setErroGeral(null)
              setDemandaPendente(null)
            }}
            disabled={enviando}
          >
            Limpar
          </button>
          <button type="submit" className="botao botao-primario" disabled={enviando}>
            {enviando ? 'Analisando…' : 'Analisar risco'}
          </button>
        </div>
      </form>
    </section>
  )
}

// Lista de seleção com os valores aceitos pelo modelo. Nos campos opcionais, a primeira opção deixa o campo vazio
// (não chamei de "Não informado" porque a época de adesão já tem o valor "NÃO INFORMADO", que é outra coisa).
function ListaDeOpcoes({ valor, opcoes, aoMudar, aoSair, opcional = false }) {
  return (
    <select value={valor} onChange={aoMudar} onBlur={aoSair}>
      <option value="">{opcional ? 'Selecione… (opcional)' : 'Selecione…'}</option>
      {opcoes.map((o) => (
        <option key={o} value={o}>
          {o}
        </option>
      ))}
    </select>
  )
}

function Campo({ rotulo, erro, ajuda, largo, children }) {
  return (
    <label className={`campo ${erro ? 'campo-invalido' : ''} ${largo ? 'campo-largo' : ''}`}>
      <span>{rotulo}</span>
      {children}
      {erro ? <small className="campo-erro">{erro}</small> : ajuda && <small>{ajuda}</small>}
    </label>
  )
}
