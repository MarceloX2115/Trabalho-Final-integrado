package com.unifsa.nipapi.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;

@Schema(description = "Atributo que influenciou a predição e o peso da sua contribuição")
public record FatorPredicao(
        @Schema(example = "assunto") String atributo,
        @Schema(example = "0.21") BigDecimal contribuicao
) {
}
