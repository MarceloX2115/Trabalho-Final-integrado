package com.unifsa.nipapi.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Schema(description = "Pedido de revisão humana de uma predição")
public record RevisaoRequest(
        @Schema(example = "A operadora já apresentou acordo com o beneficiário; o risco parece superestimado.")
        @NotBlank(message = "O motivo é obrigatório")
        @Size(max = 2000, message = "O motivo deve ter no máximo 2000 caracteres")
        String motivo
) {
}
