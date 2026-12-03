package com.unifsa.nipapi.controller;

import com.unifsa.nipapi.dto.ErroResposta;
import com.unifsa.nipapi.dto.PredicaoResponse;
import com.unifsa.nipapi.security.OpenApiConfig;
import com.unifsa.nipapi.security.UsuarioAutenticado;
import com.unifsa.nipapi.service.PredicaoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequiredArgsConstructor
@Tag(name = "Predições", description = "Predições do modelo para as demandas. Só OPERADOR gera; cada chamada grava um novo registro. Exigem login.")
@SecurityRequirement(name = OpenApiConfig.ESQUEMA_BEARER)
@ApiResponse(responseCode = "401", description = "Token ausente, inválido ou expirado",
        content = @Content(schema = @Schema(implementation = ErroResposta.class)))
public class PredicaoController {

    private static final String EXEMPLO_PREDICAO = """
            {"id":12,"demandaId":3,"usuarioId":1,"usuarioNome":"Maria Souza","resultado":"NAO_RESOLVIDA","resultadoDescricao":"Risco de a reclamação não ser resolvida na mediação","probabilidade":0.7342,"faixaRisco":"ALTO","principaisFatores":[{"atributo":"assunto","contribuicao":0.21},{"atributo":"tipo_plano","contribuicao":-0.12},{"atributo":"uf","contribuicao":0.08}],"versaoModelo":"1.0.0","dataHora":"2026-12-02T19:45:00","aviso":"Este resultado é apoio à decisão e não substitui a análise humana"}""";
    private static final String EXEMPLO_ERRO_403_DEMANDA = """
            {"timestamp":"2026-12-02T19:45:00-03:00","status":403,"erro":"Forbidden","mensagem":"Você só pode acessar ou alterar as demandas que cadastrou","caminho":"/demandas/3/predicoes"}""";
    private static final String EXEMPLO_ERRO_403_GESTOR = """
            {"timestamp":"2026-12-02T19:45:00-03:00","status":403,"erro":"Forbidden","mensagem":"Somente usuários com perfil OPERADOR podem gerar predições","caminho":"/demandas/3/predicoes"}""";
    private static final String EXEMPLO_ERRO_502 = """
            {"timestamp":"2026-12-02T19:45:00-03:00","status":502,"erro":"Bad Gateway","mensagem":"O serviço do modelo retornou o resultado '2', mas só são aceitos 0 ou 1","caminho":"/demandas/3/predicoes"}""";
    private static final String EXEMPLO_ERRO_404_DEMANDA = """
            {"timestamp":"2026-12-02T19:45:00-03:00","status":404,"erro":"Not Found","mensagem":"Demanda 3 não encontrada","caminho":"/demandas/3/predicoes"}""";
    private static final String EXEMPLO_ERRO_409 = """
            {"timestamp":"2026-12-02T19:45:00-03:00","status":409,"erro":"Conflict","mensagem":"A demanda 3 não tem a forma de contato com a ANS preenchida. Atualize a demanda antes de gerar a predição.","caminho":"/demandas/3/predicoes"}""";
    private static final String EXEMPLO_ERRO_503 = """
            {"timestamp":"2026-12-02T19:45:00-03:00","status":503,"erro":"Service Unavailable","mensagem":"O serviço do modelo de predição está indisponível no momento. Tente novamente mais tarde.","caminho":"/demandas/3/predicoes"}""";
    private static final String EXEMPLO_ERRO_403_USUARIO = """
            {"timestamp":"2026-12-02T19:45:00-03:00","status":403,"erro":"Forbidden","mensagem":"Você só pode consultar as próprias predições","caminho":"/usuarios/2/predicoes"}""";
    private static final String EXEMPLO_ERRO_404_USUARIO = """
            {"timestamp":"2026-12-02T19:45:00-03:00","status":404,"erro":"Not Found","mensagem":"Usuário 2 não encontrado","caminho":"/usuarios/2/predicoes"}""";

    private final PredicaoService predicaoService;

    @PostMapping("/demandas/{id}/predicoes")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Gera uma nova predição para a demanda",
            description = "Somente OPERADOR, e apenas nas próprias demandas. Envia os dados da demanda ao serviço do modelo "
                    + "e grava sempre um novo registro de predição associado ao usuário do token. O resultado 1 do modelo "
                    + "é gravado como NAO_RESOLVIDA e o 0 como RESOLVIDA.")
    @ApiResponse(responseCode = "201", description = "Predição gerada e registrada", content = @Content(
            schema = @Schema(implementation = PredicaoResponse.class), examples = @ExampleObject(value = EXEMPLO_PREDICAO)))
    @ApiResponse(responseCode = "403", description = "Usuário GESTOR ou demanda de outro operador", content = @Content(
            schema = @Schema(implementation = ErroResposta.class), examples = {
            @ExampleObject(name = "Perfil GESTOR", value = EXEMPLO_ERRO_403_GESTOR),
            @ExampleObject(name = "Demanda de outro operador", value = EXEMPLO_ERRO_403_DEMANDA)}))
    @ApiResponse(responseCode = "404", description = "Demanda não encontrada", content = @Content(
            schema = @Schema(implementation = ErroResposta.class), examples = @ExampleObject(value = EXEMPLO_ERRO_404_DEMANDA)))
    @ApiResponse(responseCode = "409", description = "Demanda antiga sem a forma de contato com a ANS", content = @Content(
            schema = @Schema(implementation = ErroResposta.class), examples = @ExampleObject(value = EXEMPLO_ERRO_409)))
    @ApiResponse(responseCode = "502", description = "O serviço do modelo respondeu fora do contrato (ex.: resultado diferente de 0 ou 1)",
            content = @Content(schema = @Schema(implementation = ErroResposta.class), examples = @ExampleObject(value = EXEMPLO_ERRO_502)))
    @ApiResponse(responseCode = "503", description = "Serviço do modelo fora do ar", content = @Content(
            schema = @Schema(implementation = ErroResposta.class), examples = @ExampleObject(value = EXEMPLO_ERRO_503)))
    public PredicaoResponse prever(@Parameter(example = "3") @PathVariable Long id,
                                   @AuthenticationPrincipal UsuarioAutenticado usuario) {
        return predicaoService.prever(id, usuario);
    }

    @GetMapping("/demandas/{id}/predicoes")
    @Operation(summary = "Histórico de predições da demanda",
            description = "Mais recentes primeiro. OPERADOR consulta as próprias demandas; GESTOR consulta qualquer uma.")
    @ApiResponse(responseCode = "200", description = "Histórico de predições", content = @Content(
            schema = @Schema(implementation = PredicaoResponse.class), examples = @ExampleObject(value = "[" + EXEMPLO_PREDICAO + "]")))
    @ApiResponse(responseCode = "403", description = "Demanda de outro usuário", content = @Content(
            schema = @Schema(implementation = ErroResposta.class), examples = @ExampleObject(value = EXEMPLO_ERRO_403_DEMANDA)))
    @ApiResponse(responseCode = "404", description = "Demanda não encontrada", content = @Content(
            schema = @Schema(implementation = ErroResposta.class), examples = @ExampleObject(value = EXEMPLO_ERRO_404_DEMANDA)))
    public List<PredicaoResponse> listarPorDemanda(@Parameter(example = "3") @PathVariable Long id,
                                                   @AuthenticationPrincipal UsuarioAutenticado usuario) {
        return predicaoService.listarPorDemanda(id, usuario);
    }

    @GetMapping("/usuarios/{id}/predicoes")
    @Operation(summary = "Predições feitas por um usuário",
            description = "GESTOR consulta qualquer usuário; OPERADOR só o próprio id. Mais recentes primeiro.")
    @ApiResponse(responseCode = "200", description = "Predições do usuário")
    @ApiResponse(responseCode = "403", description = "OPERADOR consultando outro usuário", content = @Content(
            schema = @Schema(implementation = ErroResposta.class), examples = @ExampleObject(value = EXEMPLO_ERRO_403_USUARIO)))
    @ApiResponse(responseCode = "404", description = "Usuário não encontrado", content = @Content(
            schema = @Schema(implementation = ErroResposta.class), examples = @ExampleObject(value = EXEMPLO_ERRO_404_USUARIO)))
    public List<PredicaoResponse> listarPorUsuario(@Parameter(example = "1") @PathVariable Long id,
                                                   @AuthenticationPrincipal UsuarioAutenticado usuario) {
        return predicaoService.listarPorUsuario(id, usuario);
    }
}
