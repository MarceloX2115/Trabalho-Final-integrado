package com.unifsa.nipapi.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.math.BigDecimal;
import java.util.List;

public record ModeloPredicaoResponse(
        @JsonProperty("probabilidade") BigDecimal probabilidade,
        @JsonProperty("resultado") Integer resultado,
        @JsonProperty("faixa") String faixa,
        @JsonProperty("fatores") List<FatorPredicao> fatores,
        @JsonProperty("versao_modelo") String versaoModelo
) {
}
