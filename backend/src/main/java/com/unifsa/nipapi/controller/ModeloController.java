package com.unifsa.nipapi.controller;

import com.unifsa.nipapi.dto.ErroResposta;
import com.unifsa.nipapi.dto.ModeloInfoResponse;
import com.unifsa.nipapi.security.OpenApiConfig;
import com.unifsa.nipapi.service.ModeloInfoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/modelo")
@RequiredArgsConstructor
@Tag(name = "Modelo", description = "Informações sobre o modelo de predição. Exigem login.")
@SecurityRequirement(name = OpenApiConfig.ESQUEMA_BEARER)
public class ModeloController {

    private static final String EXEMPLO_INFO = """
            {"versao":"1.0.0","modeloSelecionado":"Regressão Logística (Balanceada)","dataTreino":"2026-12-03 02:59:10","limiarDecisao":0.45,"faixasRisco":{"Baixo":"probabilidade < 0.35","Medio":"0.35 <= probabilidade < 0.6","Alto":"probabilidade >= 0.6"},"metricas":{"recall":0.7062,"precision":0.249,"f1_score":0.3682,"roc_auc":0.6411,"pr_auc":0.3591,"acuracia_referencia":0.5193}}""";
    private static final String EXEMPLO_ERRO_503 = """
            {"timestamp":"2026-12-03T09:30:00-03:00","status":503,"erro":"Service Unavailable","mensagem":"Os metadados do modelo não estão disponíveis no momento","caminho":"/modelo/info"}""";

    private final ModeloInfoService modeloInfoService;

    @GetMapping("/info")
    @Operation(summary = "Versão, métricas, limiar e faixas do modelo",
            description = "Qualquer usuário logado. Os dados vêm do arquivo de metadados gerado no treino "
                    + "(variável MODEL_METADATA_PATH) e são relidos a cada chamada.")
    @ApiResponse(responseCode = "200", description = "Informações do modelo", content = @Content(
            schema = @Schema(implementation = ModeloInfoResponse.class), examples = @ExampleObject(value = EXEMPLO_INFO)))
    @ApiResponse(responseCode = "401", description = "Token ausente, inválido ou expirado",
            content = @Content(schema = @Schema(implementation = ErroResposta.class)))
    @ApiResponse(responseCode = "503", description = "Arquivo de metadados ausente ou inválido", content = @Content(
            schema = @Schema(implementation = ErroResposta.class), examples = @ExampleObject(value = EXEMPLO_ERRO_503)))
    public ModeloInfoResponse info() {
        return modeloInfoService.obter();
    }
}
