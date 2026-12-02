package com.unifsa.nipapi.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.unifsa.nipapi.entity.DemandaAnalise;

public record ModeloPredicaoRequest(
        @JsonProperty("assunto") String assunto,
        @JsonProperty("natureza_nip") String naturezaNip,
        @JsonProperty("tipo_plano") String tipoPlano,
        @JsonProperty("registro_operadora") String registroOperadora,
        @JsonProperty("uf") String uf,
        @JsonProperty("mes_abertura") int mesAbertura
) {

    public static ModeloPredicaoRequest de(DemandaAnalise demanda) {
        return new ModeloPredicaoRequest(
                demanda.getAssunto(),
                demanda.getNaturezaNip(),
                demanda.getTipoPlano(),
                demanda.getRegistroOperadora(),
                demanda.getUf(),
                demanda.getDataAbertura().getMonthValue()
        );
    }
}
