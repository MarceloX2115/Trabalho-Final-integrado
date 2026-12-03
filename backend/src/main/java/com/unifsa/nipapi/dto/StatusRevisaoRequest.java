package com.unifsa.nipapi.dto;

import com.unifsa.nipapi.entity.StatusPedidoRevisao;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

@Schema(description = "Decisão do gestor sobre um pedido de revisão")
public record StatusRevisaoRequest(
        @Schema(example = "APROVADO", allowableValues = {"APROVADO", "REJEITADO"})
        @NotBlank(message = "O status é obrigatório")
        @Pattern(regexp = "APROVADO|REJEITADO", message = "O status deve ser APROVADO ou REJEITADO")
        String status
) {

    public StatusPedidoRevisao statusDecidido() {
        return StatusPedidoRevisao.valueOf(status);
    }
}
