package com.unifsa.nipapi.dto;

import com.unifsa.nipapi.entity.DemandaAnalise;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Schema(description = "Demanda NIP cadastrada")
public record DemandaResponse(
        @Schema(example = "1") Long id,
        @Schema(example = "Cobertura assistencial") String assunto,
        @Schema(example = "Assistencial") String naturezaNip,
        @Schema(example = "Coletivo empresarial") String tipoPlano,
        @Schema(example = "326305") String registroOperadora,
        @Schema(example = "SP") String uf,
        @Schema(example = "2026-11-20") LocalDate dataAbertura,
        @Schema(example = "1") Long usuarioId,
        @Schema(example = "Maria Souza") String usuarioNome,
        @Schema(example = "2026-12-02T19:30:00") LocalDateTime criadoEm,
        @Schema(example = "2026-12-02T19:30:00") LocalDateTime atualizadoEm
) {

    public static DemandaResponse de(DemandaAnalise demanda) {
        return new DemandaResponse(
                demanda.getId(),
                demanda.getAssunto(),
                demanda.getNaturezaNip(),
                demanda.getTipoPlano(),
                demanda.getRegistroOperadora(),
                demanda.getUf(),
                demanda.getDataAbertura(),
                demanda.getUsuario().getId(),
                demanda.getUsuario().getNome(),
                demanda.getCriadoEm(),
                demanda.getAtualizadoEm()
        );
    }
}
