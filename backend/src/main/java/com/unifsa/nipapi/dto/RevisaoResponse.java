package com.unifsa.nipapi.dto;

import com.unifsa.nipapi.entity.PedidoRevisao;
import com.unifsa.nipapi.entity.StatusPedidoRevisao;
import com.unifsa.nipapi.entity.Usuario;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;

@Schema(description = "Pedido de revisão humana de uma predição")
public record RevisaoResponse(
        @Schema(example = "7") Long id,
        @Schema(example = "12") Long predicaoId,
        @Schema(example = "3") Long demandaId,
        @Schema(example = "1") Long usuarioId,
        @Schema(example = "Maria Souza") String usuarioNome,
        @Schema(example = "A operadora já apresentou acordo com o beneficiário; o risco parece superestimado.") String motivo,
        @Schema(example = "PENDENTE") StatusPedidoRevisao status,
        @Schema(example = "2026-12-02T20:10:00") LocalDateTime dataSolicitacao,
        @Schema(example = "2", description = "Gestor que decidiu; vazio enquanto PENDENTE") Long decididoPorId,
        @Schema(example = "João Lima") String decididoPorNome,
        @Schema(example = "2026-12-03T09:30:00", description = "Vazio enquanto PENDENTE") LocalDateTime dataDecisao
) {

    public static RevisaoResponse de(PedidoRevisao pedido) {
        Usuario decisor = pedido.getDecididoPor();
        return new RevisaoResponse(
                pedido.getId(),
                pedido.getPredicao().getId(),
                pedido.getPredicao().getDemanda().getId(),
                pedido.getUsuario().getId(),
                pedido.getUsuario().getNome(),
                pedido.getMotivo(),
                pedido.getStatus(),
                pedido.getDataSolicitacao(),
                decisor == null ? null : decisor.getId(),
                decisor == null ? null : decisor.getNome(),
                pedido.getDataDecisao()
        );
    }
}
