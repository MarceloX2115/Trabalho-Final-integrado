package com.unifsa.nipapi.service;

import com.unifsa.nipapi.dto.DemandaRequest;
import com.unifsa.nipapi.dto.DemandaResponse;
import com.unifsa.nipapi.entity.DemandaAnalise;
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

import java.util.List;
import java.util.Locale;

@Service
@RequiredArgsConstructor
public class DemandaService {

    private final DemandaAnaliseRepository demandaRepository;
    private final PredicaoRepository predicaoRepository;
    private final UsuarioRepository usuarioRepository;

    @Transactional
    public DemandaResponse criar(DemandaRequest dados, UsuarioAutenticado usuarioAutenticado) {
        Usuario responsavel = usuarioRepository.findById(usuarioAutenticado.id())
                .orElseThrow(() -> new RecursoNaoEncontradoException("Usuário do token não encontrado"));
        DemandaAnalise demanda = new DemandaAnalise();
        demanda.setUsuario(responsavel);
        preencher(demanda, dados);
        return DemandaResponse.de(demandaRepository.saveAndFlush(demanda));
    }

    @Transactional(readOnly = true)
    public List<DemandaResponse> listar(UsuarioAutenticado usuarioAutenticado) {
        List<DemandaAnalise> demandas = usuarioAutenticado.isGestor()
                ? demandaRepository.findAllByOrderByCriadoEmDesc()
                : demandaRepository.findAllByUsuarioIdOrderByCriadoEmDesc(usuarioAutenticado.id());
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
        preencher(demanda, dados);
        return DemandaResponse.de(demandaRepository.saveAndFlush(demanda));
    }

    @Transactional
    public void excluir(Long id, UsuarioAutenticado usuarioAutenticado) {
        DemandaAnalise demanda = buscarExistente(id);
        garantirQueEhResponsavel(demanda, usuarioAutenticado);
        long quantidadePredicoes = predicaoRepository.countByDemandaId(id);
        if (quantidadePredicoes > 0) {
            throw new ConflitoException("A demanda " + id + " não pode ser excluída porque já possui "
                    + quantidadePredicoes + " predição(ões) registrada(s)");
        }
        demandaRepository.delete(demanda);
    }

    private DemandaAnalise buscarExistente(Long id) {
        return demandaRepository.findWithUsuarioById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Demanda " + id + " não encontrada"));
    }

    private void garantirQueEhResponsavel(DemandaAnalise demanda, UsuarioAutenticado usuarioAutenticado) {
        if (!demanda.getUsuario().getId().equals(usuarioAutenticado.id())) {
            throw new AcessoNegadoException("Você só pode acessar ou alterar as demandas que cadastrou");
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
