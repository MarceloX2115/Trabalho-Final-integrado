package com.unifsa.nipapi.dto;

import com.unifsa.nipapi.entity.EntidadeAuditada;
import com.unifsa.nipapi.entity.RegistroOperacao;
import com.unifsa.nipapi.entity.TipoOperacao;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;

@Schema(description = "Operação registrada na trilha de auditoria")
public record RegistroOperacaoResponse(
        @Schema(example = "41") Long id,
        @Schema(example = "2026-12-03T10:15:00") LocalDateTime dataHora,
        @Schema(example = "1") Long usuarioId,
        @Schema(example = "Maria Souza") String usuarioNome,
        @Schema(example = "PREDIZER") TipoOperacao operacao,
        @Schema(example = "PREDICAO") EntidadeAuditada entidade,
        @Schema(example = "12") Long entidadeId
) {

    public static RegistroOperacaoResponse de(RegistroOperacao registro) {
        return new RegistroOperacaoResponse(registro.getId(), registro.getDataHora(), registro.getUsuario().getId(),
                registro.getUsuario().getNome(), registro.getOperacao(), registro.getEntidade(), registro.getEntidadeId());
    }
}
