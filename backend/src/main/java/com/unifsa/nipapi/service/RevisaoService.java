package com.unifsa.nipapi.service;

import com.unifsa.nipapi.dto.RevisaoRequest;
import com.unifsa.nipapi.dto.RevisaoResponse;
import com.unifsa.nipapi.dto.StatusRevisaoRequest;
import com.unifsa.nipapi.entity.EntidadeAuditada;
import com.unifsa.nipapi.entity.PedidoRevisao;
import com.unifsa.nipapi.entity.Perfil;
import com.unifsa.nipapi.entity.Predicao;
import com.unifsa.nipapi.entity.StatusPedidoRevisao;
import com.unifsa.nipapi.entity.TipoOperacao;
import com.unifsa.nipapi.entity.Usuario;
import com.unifsa.nipapi.exception.AcessoNegadoException;
import com.unifsa.nipapi.exception.ConflitoException;
import com.unifsa.nipapi.exception.RecursoNaoEncontradoException;
import com.unifsa.nipapi.repository.PedidoRevisaoRepository;
import com.unifsa.nipapi.repository.PredicaoRepository;
import com.unifsa.nipapi.repository.UsuarioRepository;
import com.unifsa.nipapi.security.UsuarioAutenticado;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class RevisaoService {

    private final PedidoRevisaoRepository pedidoRevisaoRepository;
    private final PredicaoRepository predicaoRepository;
    private final UsuarioRepository usuarioRepository;
    private final RegistroOperacaoService registroOperacaoService;

    @Transactional
    public RevisaoResponse solicitar(Long predicaoId, RevisaoRequest dados, UsuarioAutenticado usuarioAutenticado) {
        if (usuarioAutenticado.perfil() != Perfil.OPERADOR) {
            throw new AcessoNegadoException("Somente usuários com perfil OPERADOR podem pedir revisão de predições");
        }
        Predicao predicao = buscarPredicao(predicaoId);
        garantirQueEhResponsavelPelaDemanda(predicao, usuarioAutenticado);
        if (predicao.getDemanda().getExcluidaEm() != null) {
            throw new ConflitoException("A predição " + predicaoId + " pertence a uma demanda excluída e não aceita novos pedidos de revisão");
        }
        if (pedidoRevisaoRepository.existsByPredicaoIdAndStatus(predicaoId, StatusPedidoRevisao.PENDENTE)) {
            throw new ConflitoException("A predição " + predicaoId + " já possui um pedido de revisão PENDENTE");
        }
        PedidoRevisao pedido = new PedidoRevisao();
        pedido.setPredicao(predicao);
        pedido.setUsuario(buscarUsuarioDoToken(usuarioAutenticado));
        pedido.setMotivo(dados.motivo().trim());
        PedidoRevisao salvo = pedidoRevisaoRepository.saveAndFlush(pedido);
        registroOperacaoService.registrar(usuarioAutenticado, TipoOperacao.SOLICITAR_REVISAO, EntidadeAuditada.PEDIDO_REVISAO, salvo.getId());
        return RevisaoResponse.de(salvo);
    }

    @Transactional(readOnly = true)
    public List<RevisaoResponse> listarPorPredicao(Long predicaoId, UsuarioAutenticado usuarioAutenticado) {
        Predicao predicao = buscarPredicao(predicaoId);
        if (!usuarioAutenticado.isGestor()) {
            garantirQueEhResponsavelPelaDemanda(predicao, usuarioAutenticado);
        }
        return pedidoRevisaoRepository.findAllByPredicaoIdOrderByDataSolicitacaoDesc(predicaoId).stream()
                .map(RevisaoResponse::de)
                .toList();
    }

    @Transactional
    public RevisaoResponse decidir(Long revisaoId, StatusRevisaoRequest dados, UsuarioAutenticado usuarioAutenticado) {
        if (!usuarioAutenticado.isGestor()) {
            throw new AcessoNegadoException("Somente usuários com perfil GESTOR podem decidir pedidos de revisão");
        }
        PedidoRevisao pedido = pedidoRevisaoRepository.findWithRelacionamentosById(revisaoId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Pedido de revisão " + revisaoId + " não encontrado"));
        if (pedido.getStatus() != StatusPedidoRevisao.PENDENTE) {
            throw new ConflitoException("O pedido de revisão " + revisaoId + " já foi decidido como " + pedido.getStatus());
        }
        pedido.setStatus(dados.statusDecidido());
        pedido.setDecididoPor(buscarUsuarioDoToken(usuarioAutenticado));
        pedido.setDataDecisao(LocalDateTime.now());
        PedidoRevisao salvo = pedidoRevisaoRepository.saveAndFlush(pedido);
        registroOperacaoService.registrar(usuarioAutenticado, TipoOperacao.DECIDIR_REVISAO, EntidadeAuditada.PEDIDO_REVISAO, revisaoId);
        return RevisaoResponse.de(salvo);
    }

    private Predicao buscarPredicao(Long predicaoId) {
        return predicaoRepository.findWithDemandaById(predicaoId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Predição " + predicaoId + " não encontrada"));
    }

    private void garantirQueEhResponsavelPelaDemanda(Predicao predicao, UsuarioAutenticado usuarioAutenticado) {
        if (!predicao.getDemanda().getUsuario().getId().equals(usuarioAutenticado.id())) {
            throw new AcessoNegadoException("Você só pode acessar as predições das demandas que cadastrou");
        }
    }

    private Usuario buscarUsuarioDoToken(UsuarioAutenticado usuarioAutenticado) {
        return usuarioRepository.findById(usuarioAutenticado.id())
                .orElseThrow(() -> new RecursoNaoEncontradoException("Usuário do token não encontrado"));
    }
}
