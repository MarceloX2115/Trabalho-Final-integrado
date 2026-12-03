package com.unifsa.nipapi.service;

import com.unifsa.nipapi.dto.AuditoriaPredicaoResponse;
import com.unifsa.nipapi.dto.PaginaResponse;
import com.unifsa.nipapi.entity.PedidoRevisao;
import com.unifsa.nipapi.entity.Predicao;
import com.unifsa.nipapi.exception.AcessoNegadoException;
import com.unifsa.nipapi.exception.RequisicaoInvalidaException;
import com.unifsa.nipapi.repository.PedidoRevisaoRepository;
import com.unifsa.nipapi.repository.PredicaoRepository;
import com.unifsa.nipapi.security.UsuarioAutenticado;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AuditoriaService {

    private static final List<String> FAIXAS_VALIDAS = List.of("BAIXO", "MEDIO", "ALTO");
    private static final int TAMANHO_MAXIMO_PAGINA = 200;

    private final PredicaoRepository predicaoRepository;
    private final PedidoRevisaoRepository pedidoRevisaoRepository;
    private final PredicaoService predicaoService;

    @Transactional(readOnly = true)
    public PaginaResponse<AuditoriaPredicaoResponse> listarPredicoes(LocalDate dataInicio, LocalDate dataFim, Long usuarioId,
                                                                    String faixa, Boolean comRevisao, int pagina, int tamanho,
                                                                    UsuarioAutenticado usuarioAutenticado) {
        if (!usuarioAutenticado.isGestor()) {
            throw new AcessoNegadoException("Somente usuários com perfil GESTOR podem acessar a auditoria");
        }
        validarPaginacao(pagina, tamanho);
        if (dataInicio != null && dataFim != null && dataInicio.isAfter(dataFim)) {
            throw new RequisicaoInvalidaException("O parâmetro 'dataInicio' não pode ser posterior a 'dataFim'");
        }
        String faixaNormalizada = normalizarFaixa(faixa);

        Specification<Predicao> filtros = Specification.allOf(
                aPartirDe(dataInicio), ate(dataFim), doUsuario(usuarioId), daFaixa(faixaNormalizada), comPedidoDeRevisao(comRevisao));
        Sort maisRecentesPrimeiro = Sort.by(Sort.Order.desc("dataHora"), Sort.Order.desc("id"));
        Page<Predicao> resultado = predicaoRepository.findAll(filtros, PageRequest.of(pagina, tamanho, maisRecentesPrimeiro));

        Map<Long, List<PedidoRevisao>> pedidosPorPredicao = buscarPedidosPorPredicao(resultado.getContent());
        return PaginaResponse.de(resultado, predicao -> AuditoriaPredicaoResponse.de(
                predicao,
                predicaoService.lerFatores(predicao.getPrincipaisFatores()),
                pedidosPorPredicao.getOrDefault(predicao.getId(), List.of())));
    }

    private Map<Long, List<PedidoRevisao>> buscarPedidosPorPredicao(List<Predicao> predicoes) {
        if (predicoes.isEmpty()) {
            return Map.of();
        }
        List<Long> ids = predicoes.stream().map(Predicao::getId).toList();
        return pedidoRevisaoRepository.findAllByPredicaoIdInOrderByDataSolicitacaoDesc(ids).stream()
                .collect(Collectors.groupingBy(pedido -> pedido.getPredicao().getId()));
    }

    private void validarPaginacao(int pagina, int tamanho) {
        if (pagina < 0) {
            throw new RequisicaoInvalidaException("O parâmetro 'page' deve ser maior ou igual a 0");
        }
        if (tamanho < 1 || tamanho > TAMANHO_MAXIMO_PAGINA) {
            throw new RequisicaoInvalidaException("O parâmetro 'size' deve estar entre 1 e " + TAMANHO_MAXIMO_PAGINA);
        }
    }

    private String normalizarFaixa(String faixa) {
        if (faixa == null || faixa.isBlank()) {
            return null;
        }
        String faixaNormalizada = faixa.trim().toUpperCase(Locale.ROOT);
        if (!FAIXAS_VALIDAS.contains(faixaNormalizada)) {
            throw new RequisicaoInvalidaException("O parâmetro 'faixa' aceita apenas " + String.join(", ", FAIXAS_VALIDAS));
        }
        return faixaNormalizada;
    }

    private static Specification<Predicao> aPartirDe(LocalDate dataInicio) {
        return dataInicio == null
                ? Specification.unrestricted()
                : (raiz, consulta, cb) -> cb.greaterThanOrEqualTo(raiz.get("dataHora"), dataInicio.atStartOfDay());
    }

    private static Specification<Predicao> ate(LocalDate dataFim) {
        return dataFim == null
                ? Specification.unrestricted()
                : (raiz, consulta, cb) -> cb.lessThan(raiz.get("dataHora"), dataFim.plusDays(1).atStartOfDay());
    }

    private static Specification<Predicao> doUsuario(Long usuarioId) {
        return usuarioId == null
                ? Specification.unrestricted()
                : (raiz, consulta, cb) -> cb.equal(raiz.get("usuario").get("id"), usuarioId);
    }

    private static Specification<Predicao> comPedidoDeRevisao(Boolean comRevisao) {
        if (comRevisao == null) {
            return Specification.unrestricted();
        }
        return (raiz, consulta, cb) -> {
            Subquery<Long> pedidos = consulta.subquery(Long.class);
            Root<PedidoRevisao> pedido = pedidos.from(PedidoRevisao.class);
            pedidos.select(pedido.get("id")).where(cb.equal(pedido.get("predicao"), raiz));
            return comRevisao ? cb.exists(pedidos) : cb.not(cb.exists(pedidos));
        };
    }

    private static Specification<Predicao> daFaixa(String faixa) {
        return faixa == null
                ? Specification.unrestricted()
                : (raiz, consulta, cb) -> cb.equal(raiz.get("faixaRisco"), faixa);
    }
}
