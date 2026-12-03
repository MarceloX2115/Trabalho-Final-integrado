package com.unifsa.nipapi.service;

import com.unifsa.nipapi.dto.AuditoriaPredicaoResponse;
import com.unifsa.nipapi.dto.FiltroAuditoriaPredicoes;
import com.unifsa.nipapi.dto.PaginaResponse;
import com.unifsa.nipapi.dto.RegistroOperacaoResponse;
import com.unifsa.nipapi.entity.PedidoRevisao;
import com.unifsa.nipapi.entity.Predicao;
import com.unifsa.nipapi.entity.RegistroOperacao;
import com.unifsa.nipapi.entity.TipoOperacao;
import com.unifsa.nipapi.exception.AcessoNegadoException;
import com.unifsa.nipapi.exception.RequisicaoInvalidaException;
import com.unifsa.nipapi.repository.PedidoRevisaoRepository;
import com.unifsa.nipapi.repository.PredicaoRepository;
import com.unifsa.nipapi.repository.RegistroOperacaoRepository;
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
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AuditoriaService {

    private static final List<String> FAIXAS_VALIDAS = List.of("BAIXO", "MEDIO", "ALTO");
    private static final int TAMANHO_MAXIMO_PAGINA = 200;
    private static final int TAMANHO_LOTE_CONSULTA = 1000;
    private static final Sort MAIS_RECENTES_PRIMEIRO = Sort.by(Sort.Order.desc("dataHora"), Sort.Order.desc("id"));

    private final PredicaoRepository predicaoRepository;
    private final PedidoRevisaoRepository pedidoRevisaoRepository;
    private final RegistroOperacaoRepository registroOperacaoRepository;
    private final PredicaoService predicaoService;
    private final GeradorCsvPredicoes geradorCsvPredicoes;

    @Transactional(readOnly = true)
    public PaginaResponse<AuditoriaPredicaoResponse> listarPredicoes(FiltroAuditoriaPredicoes filtro, int pagina, int tamanho,
                                                                    UsuarioAutenticado usuarioAutenticado) {
        exigirGestor(usuarioAutenticado);
        validarPaginacao(pagina, tamanho);
        Specification<Predicao> especificacao = especificacaoDePredicoes(filtro);
        Page<Predicao> resultado = predicaoRepository.findAll(especificacao, PageRequest.of(pagina, tamanho, MAIS_RECENTES_PRIMEIRO));
        Map<Long, List<PedidoRevisao>> pedidosPorPredicao = buscarPedidosPorPredicao(resultado.getContent());
        return PaginaResponse.de(resultado, predicao -> AuditoriaPredicaoResponse.de(
                predicao,
                predicaoService.lerFatores(predicao.getPrincipaisFatores()),
                pedidosPorPredicao.getOrDefault(predicao.getId(), List.of())));
    }

    @Transactional(readOnly = true)
    public byte[] exportarPredicoesCsv(FiltroAuditoriaPredicoes filtro, UsuarioAutenticado usuarioAutenticado) {
        exigirGestor(usuarioAutenticado);
        List<Predicao> predicoes = predicaoRepository.findAll(especificacaoDePredicoes(filtro), MAIS_RECENTES_PRIMEIRO);
        return geradorCsvPredicoes.gerar(predicoes, buscarPedidosPorPredicao(predicoes));
    }

    @Transactional(readOnly = true)
    public PaginaResponse<RegistroOperacaoResponse> listarOperacoes(LocalDate dataInicio, LocalDate dataFim, Long usuarioId,
                                                                    TipoOperacao operacao, int pagina, int tamanho,
                                                                    UsuarioAutenticado usuarioAutenticado) {
        exigirGestor(usuarioAutenticado);
        validarPaginacao(pagina, tamanho);
        validarPeriodo(dataInicio, dataFim);
        Specification<RegistroOperacao> especificacao = Specification.allOf(
                aPartirDe(dataInicio), ate(dataFim), doUsuario(usuarioId), daOperacao(operacao));
        Page<RegistroOperacao> resultado = registroOperacaoRepository.findAll(
                especificacao, PageRequest.of(pagina, tamanho, MAIS_RECENTES_PRIMEIRO));
        return PaginaResponse.de(resultado, RegistroOperacaoResponse::de);
    }

    private Specification<Predicao> especificacaoDePredicoes(FiltroAuditoriaPredicoes filtro) {
        validarPeriodo(filtro.dataInicio(), filtro.dataFim());
        String faixa = normalizarFaixa(filtro.faixa());
        return Specification.<Predicao>allOf(
                aPartirDe(filtro.dataInicio()),
                ate(filtro.dataFim()),
                doUsuario(filtro.usuarioId()),
                daFaixa(faixa),
                comPedidoDeRevisao(filtro.comRevisao()));
    }

    private Map<Long, List<PedidoRevisao>> buscarPedidosPorPredicao(List<Predicao> predicoes) {
        if (predicoes.isEmpty()) {
            return Map.of();
        }
        List<Long> ids = predicoes.stream().map(Predicao::getId).toList();
        List<PedidoRevisao> pedidos = new ArrayList<>();
        for (int inicio = 0; inicio < ids.size(); inicio += TAMANHO_LOTE_CONSULTA) {
            List<Long> lote = ids.subList(inicio, Math.min(inicio + TAMANHO_LOTE_CONSULTA, ids.size()));
            pedidos.addAll(pedidoRevisaoRepository.findAllByPredicaoIdInOrderByDataSolicitacaoDesc(lote));
        }
        return pedidos.stream().collect(Collectors.groupingBy(pedido -> pedido.getPredicao().getId()));
    }

    private void exigirGestor(UsuarioAutenticado usuarioAutenticado) {
        if (!usuarioAutenticado.isGestor()) {
            throw new AcessoNegadoException("Somente usuários com perfil GESTOR podem acessar a auditoria");
        }
    }

    private void validarPaginacao(int pagina, int tamanho) {
        if (pagina < 0) {
            throw new RequisicaoInvalidaException("O parâmetro 'page' deve ser maior ou igual a 0");
        }
        if (tamanho < 1 || tamanho > TAMANHO_MAXIMO_PAGINA) {
            throw new RequisicaoInvalidaException("O parâmetro 'size' deve estar entre 1 e " + TAMANHO_MAXIMO_PAGINA);
        }
    }

    private void validarPeriodo(LocalDate dataInicio, LocalDate dataFim) {
        if (dataInicio != null && dataFim != null && dataInicio.isAfter(dataFim)) {
            throw new RequisicaoInvalidaException("O parâmetro 'dataInicio' não pode ser posterior a 'dataFim'");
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

    private static <T> Specification<T> aPartirDe(LocalDate dataInicio) {
        return dataInicio == null
                ? Specification.unrestricted()
                : (raiz, consulta, cb) -> cb.greaterThanOrEqualTo(raiz.get("dataHora"), dataInicio.atStartOfDay());
    }

    private static <T> Specification<T> ate(LocalDate dataFim) {
        return dataFim == null
                ? Specification.unrestricted()
                : (raiz, consulta, cb) -> cb.lessThan(raiz.get("dataHora"), dataFim.plusDays(1).atStartOfDay());
    }

    private static <T> Specification<T> doUsuario(Long usuarioId) {
        return usuarioId == null
                ? Specification.unrestricted()
                : (raiz, consulta, cb) -> cb.equal(raiz.get("usuario").get("id"), usuarioId);
    }

    private static Specification<RegistroOperacao> daOperacao(TipoOperacao operacao) {
        return operacao == null
                ? Specification.unrestricted()
                : (raiz, consulta, cb) -> cb.equal(raiz.get("operacao"), operacao);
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
