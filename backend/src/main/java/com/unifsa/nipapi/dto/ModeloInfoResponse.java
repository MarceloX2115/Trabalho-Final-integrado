package com.unifsa.nipapi.dto;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.util.Map;

@JsonIgnoreProperties(ignoreUnknown = true)
@Schema(description = "Informações do modelo de predição em uso, lidas do arquivo de metadados do treino")
public record ModeloInfoResponse(
        @Schema(example = "1.0.0") String versao,
        @JsonAlias("modelo_selecionado") @Schema(example = "Regressão Logística (Balanceada)") String modeloSelecionado,
        @JsonAlias("data_treino") @Schema(example = "2026-12-03 02:59:10") String dataTreino,
        @JsonAlias("limiar_decisao")
        @Schema(example = "0.45", description = "Probabilidade a partir da qual o resultado é 1 (risco de não ser resolvida)")
        BigDecimal limiarDecisao,
        @JsonAlias("faixas_risco")
        @Schema(example = "{\"Baixo\":\"probabilidade < 0.35\",\"Medio\":\"0.35 <= probabilidade < 0.6\",\"Alto\":\"probabilidade >= 0.6\"}")
        Map<String, String> faixasRisco,
        @JsonAlias("metricas_teste")
        @Schema(example = "{\"recall\":0.7062,\"precision\":0.249,\"f1_score\":0.3682,\"roc_auc\":0.6411,\"pr_auc\":0.3591,\"acuracia_referencia\":0.5193}")
        Map<String, BigDecimal> metricas
) {
}
