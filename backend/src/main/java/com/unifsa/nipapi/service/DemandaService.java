package com.unifsa.nipapi.service;

import com.unifsa.nipapi.dto.DemandaRequest;
import com.unifsa.nipapi.dto.DemandaResponse;
import com.unifsa.nipapi.entity.DemandaAnalise;
import com.unifsa.nipapi.entity.EntidadeAuditada;
import com.unifsa.nipapi.entity.TipoOperacao;
import com.unifsa.nipapi.entity.Usuario;
import com.unifsa.nipapi.exception.AcessoNegadoException;
import com.unifsa.nipapi.exception.ConflitoException;
import com.unifsa.nipapi.exception.RecursoNaoEncontradoException;
import com.unifsa.nipapi.repository.DemandaAnaliseRepository;
import com.unifsa.nipapi.repository.PredicaoRepository;
import com.unifsa.nipapi.repository.UsuarioRepository;
import com.unifsa.nipapi.security.UsuarioAutenticado;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;

@Service
@RequiredArgsConstructor
public class DemandaService {

    private static final String DEMANDA_JA_ANALISADA = "Demanda já analisada não pode ser alterada. Cadastre uma nova demanda.";

    private final DemandaAnaliseRepository demandaRepository;
    private final UsuarioRepository usuarioRepository;
    private final PredicaoRepository predicaoRepository;
    private final RegistroOperacaoService registroOperacaoService;

    @Transactional
    public DemandaResponse criar(DemandaRequest dados, UsuarioAutenticado usuarioAutenticado) {
        Usuario responsavel = usuarioRepository.findById(usuarioAutenticado.id())
                .orElseThrow(() -> new RecursoNaoEncontradoException("Usuário do token não encontrado"));
        DemandaAnalise demanda = new DemandaAnalise();
        demanda.setUsuario(responsavel);
        preencher(demanda, dados);
        DemandaAnalise salva = demandaRepository.saveAndFlush(demanda);
        registroOperacaoService.registrar(usuarioAutenticado, TipoOperacao.CRIAR, EntidadeAuditada.DEMANDA_ANALISE, salva.getId());
        return DemandaResponse.de(salva);
    }

    @Transactional(readOnly = true)
    public List<DemandaResponse> listar(UsuarioAutenticado usuarioAutenticado) {
        List<DemandaAnalise> demandas = usuarioAutenticado.isGestor()
                ? demandaRepository.findAllByExcluidaEmIsNullOrderByCriadoEmDesc()
                : demandaRepository.findAllByUsuarioIdAndExcluidaEmIsNullOrderByCriadoEmDesc(usuarioAutenticado.id());
        return demandas.stream().map(DemandaResponse::de).toList();
    }

    @Transactional(readOnly = true)
    public DemandaResponse buscar(Long id, UsuarioAutenticado usuarioAutenticado) {
        return DemandaResponse.de(carregarComPermissaoDeLeitura(id, usuarioAutenticado));
    }

    @Transactional(readOnly = true)
    public DemandaAnalise carregarComPermissaoDeLeitura(Long id, UsuarioAutenticado usuarioAutenticado) {
        DemandaAnalise demanda = buscarExistente(id);
        if (!usuarioAutenticado.isGestor()) {
            garantirQueEhResponsavel(demanda, usuarioAutenticado);
        }
        return demanda;
    }

    @Transactional(readOnly = true)
    public DemandaAnalise carregarComPermissaoDeAlteracao(Long id, UsuarioAutenticado usuarioAutenticado) {
        DemandaAnalise demanda = buscarExistente(id);
        garantirQueEhResponsavel(demanda, usuarioAutenticado);
        return demanda;
    }

    @Transactional
    public DemandaResponse atualizar(Long id, DemandaRequest dados, UsuarioAutenticado usuarioAutenticado) {
        DemandaAnalise demanda = buscarExistente(id);
        garantirQueEhResponsavel(demanda, usuarioAutenticado);
        garantirQueNaoFoiAnalisada(demanda);
        preencher(demanda, dados);
        DemandaAnalise salva = demandaRepository.saveAndFlush(demanda);
        registroOperacaoService.registrar(usuarioAutenticado, TipoOperacao.ATUALIZAR, EntidadeAuditada.DEMANDA_ANALISE, id);
        return DemandaResponse.de(salva);
    }

    @Transactional
    public void excluir(Long id, UsuarioAutenticado usuarioAutenticado) {
        DemandaAnalise demanda = buscarExistente(id);
        garantirQueEhResponsavel(demanda, usuarioAutenticado);
        garantirQueNaoFoiAnalisada(demanda);
        demanda.setExcluidaEm(LocalDateTime.now());
        demanda.setExcluidaPor(usuarioRepository.getReferenceById(usuarioAutenticado.id()));
        demandaRepository.saveAndFlush(demanda);
        registroOperacaoService.registrar(usuarioAutenticado, TipoOperacao.EXCLUIR, EntidadeAuditada.DEMANDA_ANALISE, id);
    }

    private DemandaAnalise buscarExistente(Long id) {
        return demandaRepository.findWithUsuarioByIdAndExcluidaEmIsNull(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Demanda " + id + " não encontrada"));
    }

    private void garantirQueEhResponsavel(DemandaAnalise demanda, UsuarioAutenticado usuarioAutenticado) {
        if (!demanda.getUsuario().getId().equals(usuarioAutenticado.id())) {
            throw new AcessoNegadoException("Você só pode acessar ou alterar as demandas que cadastrou");
        }
    }

    private void garantirQueNaoFoiAnalisada(DemandaAnalise demanda) {
        if (predicaoRepository.existsByDemandaId(demanda.getId())) {
            throw new ConflitoException(DEMANDA_JA_ANALISADA);
        }
    }

    private void preencher(DemandaAnalise demanda, DemandaRequest dados) {
        demanda.setAssunto(dados.assunto().trim());
        demanda.setNaturezaNip(dados.naturezaNip().trim());
        demanda.setTipoPlano(dados.tipoPlano().trim());
        demanda.setRegistroOperadora(dados.registroOperadora());
        demanda.setUf(dados.uf().toUpperCase(Locale.ROOT));
        demanda.setDataAbertura(dados.dataAbertura());
        demanda.setFormaContatoAns(dados.formaContatoAns().trim());
        demanda.setModalidadeOperadora(textoOpcional(dados.modalidadeOperadora()));
        demanda.setEpocaAdesaoPlano(textoOpcional(dados.epocaAdesaoPlano()));
        demanda.setTiposCoberturasContratadas(textoOpcional(dados.tiposCoberturasContratadas()));
        String ufLocalAtendimento = textoOpcional(dados.ufLocalAtendimento());
        demanda.setUfLocalAtendimento(ufLocalAtendimento == null ? null : ufLocalAtendimento.toUpperCase(Locale.ROOT));
    }

    private String textoOpcional(String valor) {
        return valor == null || valor.isBlank() ? null : valor.trim();
    }
}
