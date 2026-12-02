package com.unifsa.nipapi.dto;

import com.unifsa.nipapi.entity.Predicao;
import com.unifsa.nipapi.entity.ResultadoPredicao;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Schema(description = "Predição registrada para uma demanda")
public record PredicaoResponse(
        @Schema(example = "12") Long id,
        @Schema(example = "3") Long demandaId,
        @Schema(example = "1") Long usuarioId,
        @Schema(example = "Maria Souza") String usuarioNome,
        @Schema(example = "NAO_RESOLVIDA", description = "NAO_RESOLVIDA quando o modelo retorna 1; RESOLVIDA quando retorna 0")
        ResultadoPredicao resultado,
        @Schema(example = "Risco de a reclamação não ser resolvida na mediação") String resultadoDescricao,
        @Schema(example = "0.7342") BigDecimal probabilidade,
        @Schema(example = "ALTO", allowableValues = {"BAIXO", "MEDIO", "ALTO"}) String faixaRisco,
        List<FatorPredicao> principaisFatores,
        @Schema(example = "1.0.0") String versaoModelo,
        @Schema(example = "2026-12-02T19:45:00") LocalDateTime dataHora,
        @Schema(example = AVISO) String aviso
) {

    public static final String AVISO = "Este resultado é apoio à decisão e não substitui a análise humana";

    public static PredicaoResponse de(Predicao predicao, List<FatorPredicao> fatores) {
        return new PredicaoResponse(
                predicao.getId(),
                predicao.getDemanda().getId(),
                predicao.getUsuario().getId(),
                predicao.getUsuario().getNome(),
                predicao.getResultado(),
                predicao.getResultado().getDescricao(),
                predicao.getProbabilidade(),
                predicao.getFaixaRisco(),
                fatores,
                predicao.getVersaoModelo(),
                predicao.getDataHora(),
                AVISO
        );
    }
}
