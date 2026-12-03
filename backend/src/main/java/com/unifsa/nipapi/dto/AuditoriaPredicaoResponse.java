package com.unifsa.nipapi.dto;

import com.unifsa.nipapi.entity.PedidoRevisao;
import com.unifsa.nipapi.entity.Predicao;
import com.unifsa.nipapi.entity.ResultadoPredicao;
import com.unifsa.nipapi.entity.StatusPedidoRevisao;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Schema(description = "Predição registrada, com a demanda, o usuário e a situação da revisão humana")
public record AuditoriaPredicaoResponse(
        @Schema(example = "12") Long id,
        @Schema(example = "2026-12-02T19:45:00") LocalDateTime dataHora,
        @Schema(example = "NAO_RESOLVIDA") ResultadoPredicao resultado,
        @Schema(example = "Risco de a reclamação não ser resolvida na mediação") String resultadoDescricao,
        @Schema(example = "0.7342") BigDecimal probabilidade,
        @Schema(example = "ALTO", allowableValues = {"BAIXO", "MEDIO", "ALTO"}) String faixaRisco,
        List<FatorPredicao> principaisFatores,
        @Schema(example = "1.0.0") String versaoModelo,
        @Schema(example = "1") Long usuarioId,
        @Schema(example = "Maria Souza") String usuarioNome,
        DemandaResumo demanda,
        @Schema(example = "true") boolean possuiPedidoRevisao,
        @Schema(example = "1") int quantidadePedidosRevisao,
        @Schema(example = "PENDENTE", description = "Status do pedido de revisão mais recente; vazio quando não há pedido")
        StatusPedidoRevisao statusRevisao,
        @Schema(description = "Pedido de revisão mais recente; null quando não há pedido", nullable = true)
        RevisaoResponse revisao
) {

    public static AuditoriaPredicaoResponse de(Predicao predicao, List<FatorPredicao> fatores, List<PedidoRevisao> pedidosMaisRecentesPrimeiro) {
        PedidoRevisao maisRecente = pedidosMaisRecentesPrimeiro.isEmpty() ? null : pedidosMaisRecentesPrimeiro.getFirst();
        return new AuditoriaPredicaoResponse(
                predicao.getId(),
                predicao.getDataHora(),
                predicao.getResultado(),
                predicao.getResultado().getDescricao(),
                predicao.getProbabilidade(),
                predicao.getFaixaRisco(),
                fatores,
                predicao.getVersaoModelo(),
                predicao.getUsuario().getId(),
                predicao.getUsuario().getNome(),
                DemandaResumo.de(predicao.getDemanda()),
                !pedidosMaisRecentesPrimeiro.isEmpty(),
                pedidosMaisRecentesPrimeiro.size(),
                maisRecente == null ? null : maisRecente.getStatus(),
                maisRecente == null ? null : RevisaoResponse.de(maisRecente)
        );
    }
}
