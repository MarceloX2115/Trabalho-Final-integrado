package com.unifsa.nipapi.dto;

import com.unifsa.nipapi.entity.DemandaAnalise;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDate;

@Schema(description = "Dados principais da demanda analisada")
public record DemandaResumo(
        @Schema(example = "3") Long id,
        @Schema(example = "Cobertura de exame") String assunto,
        @Schema(example = "Assistencial") String naturezaNip,
        @Schema(example = "Coletivo empresarial") String tipoPlano,
        @Schema(example = "123456") String registroOperadora,
        @Schema(example = "PI") String uf,
        @Schema(example = "2026-08-15") LocalDate dataAbertura
) {

    public static DemandaResumo de(DemandaAnalise demanda) {
        return new DemandaResumo(demanda.getId(), demanda.getAssunto(), demanda.getNaturezaNip(), demanda.getTipoPlano(),
                demanda.getRegistroOperadora(), demanda.getUf(), demanda.getDataAbertura());
    }
}
