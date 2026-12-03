package com.unifsa.nipapi.controller;

import com.unifsa.nipapi.dto.DemandaRequest;
import com.unifsa.nipapi.dto.DemandaResponse;
import com.unifsa.nipapi.dto.ErroResposta;
import com.unifsa.nipapi.security.OpenApiConfig;
import com.unifsa.nipapi.security.UsuarioAutenticado;
import com.unifsa.nipapi.service.DemandaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/demandas")
@RequiredArgsConstructor
@Tag(name = "Demandas", description = "CRUD de demandas NIP. OPERADOR acessa só as próprias; GESTOR vê todas. Exigem login.")
@SecurityRequirement(name = OpenApiConfig.ESQUEMA_BEARER)
@ApiResponse(responseCode = "401", description = "Token ausente, inválido ou expirado",
        content = @Content(schema = @Schema(implementation = ErroResposta.class)))
public class DemandaController {

    private static final String EXEMPLO_ERRO_400 = """
            {"timestamp":"2026-12-02T19:30:00-03:00","status":400,"erro":"Bad Request","mensagem":"Dados inválidos","caminho":"/demandas","campos":[{"campo":"uf","mensagem":"A UF deve ser uma das 27 siglas de unidades federativas do Brasil"}]}""";
    private static final String EXEMPLO_ERRO_400_NOVOS_CAMPOS = """
            {"timestamp":"2026-12-02T19:30:00-03:00","status":400,"erro":"Bad Request","mensagem":"Dados inválidos","caminho":"/demandas","campos":[{"campo":"formaContatoAns","mensagem":"A forma de contato com a ANS é obrigatória"},{"campo":"ufLocalAtendimento","mensagem":"A UF do local de atendimento deve ser uma das 27 siglas de unidades federativas do Brasil"}]}""";
    private static final String EXEMPLO_ERRO_400_FORA_DA_LISTA = """
            {"timestamp":"2026-12-02T19:30:00-03:00","status":400,"erro":"Bad Request","mensagem":"Dados inválidos","caminho":"/demandas","campos":[{"campo":"assunto","mensagem":"O assunto deve ser um dos 19 valores aceitos pelo modelo, escrito por completo (ex.: 'Produto ou Plano >> Cobertura >> Carência')"},{"campo":"tipoPlano","mensagem":"O tipo de plano deve ser um destes valores: Coletivo Empresarial; Coletivo por Adesão; Individual ou Familiar"}]}""";
    private static final String EXEMPLO_ERRO_403 = """
            {"timestamp":"2026-12-02T19:30:00-03:00","status":403,"erro":"Forbidden","mensagem":"Você só pode acessar ou alterar as demandas que cadastrou","caminho":"/demandas/7"}""";
    private static final String EXEMPLO_ERRO_404 = """
            {"timestamp":"2026-12-02T19:30:00-03:00","status":404,"erro":"Not Found","mensagem":"Demanda 7 não encontrada","caminho":"/demandas/7"}""";

    private static final String EXEMPLO_ERRO_409_JA_ANALISADA = """
            {"timestamp":"2026-12-03T15:00:00-03:00","status":409,"erro":"Conflict","mensagem":"Demanda já analisada não pode ser alterada. Cadastre uma nova demanda.","caminho":"/demandas/7"}""";

    private final DemandaService demandaService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Cadastra uma demanda", description = "O responsável pela demanda é o usuário do token.")
    @ApiResponse(responseCode = "201", description = "Demanda cadastrada")
    @ApiResponse(responseCode = "400", description = "Dados inválidos", content = @Content(
            schema = @Schema(implementation = ErroResposta.class), examples = {
            @ExampleObject(name = "UF inválida", value = EXEMPLO_ERRO_400),
            @ExampleObject(name = "Forma de contato vazia e UF do atendimento inválida", value = EXEMPLO_ERRO_400_NOVOS_CAMPOS),
            @ExampleObject(name = "Valor fora da lista aceita pelo modelo", value = EXEMPLO_ERRO_400_FORA_DA_LISTA)}))
    public DemandaResponse criar(@Valid @RequestBody DemandaRequest dados,
                                 @AuthenticationPrincipal UsuarioAutenticado usuario) {
        return demandaService.criar(dados, usuario);
    }

    @GetMapping
    @Operation(summary = "Lista demandas", description = "OPERADOR recebe só as próprias; GESTOR recebe todas. Mais recentes primeiro.")
    @ApiResponse(responseCode = "200", description = "Lista de demandas")
    public List<DemandaResponse> listar(@AuthenticationPrincipal UsuarioAutenticado usuario) {
        return demandaService.listar(usuario);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Busca uma demanda pelo id")
    @ApiResponse(responseCode = "200", description = "Demanda encontrada")
    @ApiResponse(responseCode = "403", description = "Demanda de outro usuário", content = @Content(
            schema = @Schema(implementation = ErroResposta.class), examples = @ExampleObject(value = EXEMPLO_ERRO_403)))
    @ApiResponse(responseCode = "404", description = "Demanda não encontrada ou excluída", content = @Content(
            schema = @Schema(implementation = ErroResposta.class), examples = @ExampleObject(value = EXEMPLO_ERRO_404)))
    public DemandaResponse buscar(@Parameter(example = "1") @PathVariable Long id,
                                  @AuthenticationPrincipal UsuarioAutenticado usuario) {
        return demandaService.buscar(id, usuario);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Altera uma demanda", description = "Somente o usuário que cadastrou a demanda pode alterá-la, e só enquanto "
            + "ela não tiver predição. Depois da primeira predição a demanda fica bloqueada, para que o resultado continue "
            + "correspondendo aos dados analisados; para mudar os dados, cadastre uma nova demanda.")
    @ApiResponse(responseCode = "200", description = "Demanda alterada")
    @ApiResponse(responseCode = "400", description = "Dados inválidos", content = @Content(
            schema = @Schema(implementation = ErroResposta.class), examples = {
            @ExampleObject(name = "UF inválida", value = EXEMPLO_ERRO_400),
            @ExampleObject(name = "Forma de contato vazia e UF do atendimento inválida", value = EXEMPLO_ERRO_400_NOVOS_CAMPOS),
            @ExampleObject(name = "Valor fora da lista aceita pelo modelo", value = EXEMPLO_ERRO_400_FORA_DA_LISTA)}))
    @ApiResponse(responseCode = "403", description = "Demanda de outro usuário", content = @Content(
            schema = @Schema(implementation = ErroResposta.class), examples = @ExampleObject(value = EXEMPLO_ERRO_403)))
    @ApiResponse(responseCode = "404", description = "Demanda não encontrada ou excluída", content = @Content(
            schema = @Schema(implementation = ErroResposta.class), examples = @ExampleObject(value = EXEMPLO_ERRO_404)))
    @ApiResponse(responseCode = "409", description = "Demanda já tem predição e não pode ser alterada", content = @Content(
            schema = @Schema(implementation = ErroResposta.class), examples = @ExampleObject(value = EXEMPLO_ERRO_409_JA_ANALISADA)))
    public DemandaResponse atualizar(@Parameter(example = "1") @PathVariable Long id,
                                     @Valid @RequestBody DemandaRequest dados,
                                     @AuthenticationPrincipal UsuarioAutenticado usuario) {
        return demandaService.atualizar(id, dados, usuario);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Exclui uma demanda",
            description = "Somente o usuário que cadastrou pode excluir, e só enquanto a demanda não tiver predição. Demandas já "
                    + "analisadas ficam preservadas para a auditoria. A exclusão é lógica: a demanda some das listagens e da consulta "
                    + "por id, mas continua no banco.")
    @ApiResponse(responseCode = "204", description = "Demanda excluída")
    @ApiResponse(responseCode = "403", description = "Demanda de outro usuário", content = @Content(
            schema = @Schema(implementation = ErroResposta.class), examples = @ExampleObject(value = EXEMPLO_ERRO_403)))
    @ApiResponse(responseCode = "404", description = "Demanda não encontrada ou excluída", content = @Content(
            schema = @Schema(implementation = ErroResposta.class), examples = @ExampleObject(value = EXEMPLO_ERRO_404)))
    @ApiResponse(responseCode = "409", description = "Demanda já tem predição e não pode ser excluída", content = @Content(
            schema = @Schema(implementation = ErroResposta.class), examples = @ExampleObject(value = EXEMPLO_ERRO_409_JA_ANALISADA)))
    public void excluir(@Parameter(example = "1") @PathVariable Long id,
                        @AuthenticationPrincipal UsuarioAutenticado usuario) {
        demandaService.excluir(id, usuario);
    }
}
