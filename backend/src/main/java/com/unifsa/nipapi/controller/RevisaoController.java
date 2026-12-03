package com.unifsa.nipapi.controller;

import com.unifsa.nipapi.dto.ErroResposta;
import com.unifsa.nipapi.dto.RevisaoRequest;
import com.unifsa.nipapi.dto.RevisaoResponse;
import com.unifsa.nipapi.dto.StatusRevisaoRequest;
import com.unifsa.nipapi.security.OpenApiConfig;
import com.unifsa.nipapi.security.UsuarioAutenticado;
import com.unifsa.nipapi.service.RevisaoService;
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
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequiredArgsConstructor
@Tag(name = "Revisões", description = "Pedidos de revisão humana das predições. OPERADOR pede; GESTOR decide. Exigem login.")
@SecurityRequirement(name = OpenApiConfig.ESQUEMA_BEARER)
@ApiResponse(responseCode = "401", description = "Token ausente, inválido ou expirado",
        content = @Content(schema = @Schema(implementation = ErroResposta.class)))
public class RevisaoController {

    private static final String EXEMPLO_PEDIDO_PENDENTE = """
            {"id":7,"predicaoId":12,"demandaId":3,"usuarioId":1,"usuarioNome":"Maria Souza","motivo":"A operadora já apresentou acordo com o beneficiário; o risco parece superestimado.","status":"PENDENTE","dataSolicitacao":"2026-12-02T20:10:00"}""";
    private static final String EXEMPLO_PEDIDO_DECIDIDO = """
            {"id":7,"predicaoId":12,"demandaId":3,"usuarioId":1,"usuarioNome":"Maria Souza","motivo":"A operadora já apresentou acordo com o beneficiário; o risco parece superestimado.","status":"APROVADO","dataSolicitacao":"2026-12-02T20:10:00","decididoPorId":2,"decididoPorNome":"João Lima","dataDecisao":"2026-12-03T09:30:00"}""";
    private static final String EXEMPLO_ERRO_400_MOTIVO = """
            {"timestamp":"2026-12-02T20:10:00-03:00","status":400,"erro":"Bad Request","mensagem":"Dados inválidos","caminho":"/predicoes/12/revisoes","campos":[{"campo":"motivo","mensagem":"O motivo é obrigatório"}]}""";
    private static final String EXEMPLO_ERRO_400_STATUS = """
            {"timestamp":"2026-12-03T09:30:00-03:00","status":400,"erro":"Bad Request","mensagem":"Dados inválidos","caminho":"/revisoes/7/status","campos":[{"campo":"status","mensagem":"O status deve ser APROVADO ou REJEITADO"}]}""";
    private static final String EXEMPLO_ERRO_403_GESTOR = """
            {"timestamp":"2026-12-02T20:10:00-03:00","status":403,"erro":"Forbidden","mensagem":"Somente usuários com perfil OPERADOR podem pedir revisão de predições","caminho":"/predicoes/12/revisoes"}""";
    private static final String EXEMPLO_ERRO_403_DEMANDA = """
            {"timestamp":"2026-12-02T20:10:00-03:00","status":403,"erro":"Forbidden","mensagem":"Você só pode acessar as predições das demandas que cadastrou","caminho":"/predicoes/12/revisoes"}""";
    private static final String EXEMPLO_ERRO_403_OPERADOR = """
            {"timestamp":"2026-12-03T09:30:00-03:00","status":403,"erro":"Forbidden","mensagem":"Somente usuários com perfil GESTOR podem decidir pedidos de revisão","caminho":"/revisoes/7/status"}""";
    private static final String EXEMPLO_ERRO_404_PREDICAO = """
            {"timestamp":"2026-12-02T20:10:00-03:00","status":404,"erro":"Not Found","mensagem":"Predição 12 não encontrada","caminho":"/predicoes/12/revisoes"}""";
    private static final String EXEMPLO_ERRO_404_REVISAO = """
            {"timestamp":"2026-12-03T09:30:00-03:00","status":404,"erro":"Not Found","mensagem":"Pedido de revisão 7 não encontrado","caminho":"/revisoes/7/status"}""";
    private static final String EXEMPLO_ERRO_409_PENDENTE = """
            {"timestamp":"2026-12-02T20:10:00-03:00","status":409,"erro":"Conflict","mensagem":"A predição 12 já possui um pedido de revisão PENDENTE","caminho":"/predicoes/12/revisoes"}""";
    private static final String EXEMPLO_ERRO_409_DECIDIDO = """
            {"timestamp":"2026-12-03T09:30:00-03:00","status":409,"erro":"Conflict","mensagem":"O pedido de revisão 7 já foi decidido como APROVADO","caminho":"/revisoes/7/status"}""";

    private final RevisaoService revisaoService;

    @PostMapping("/predicoes/{id}/revisoes")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Pede a revisão humana de uma predição",
            description = "Somente o OPERADOR dono da demanda. Cria um pedido PENDENTE ligado à predição e ao usuário do token. "
                    + "Não é permitido abrir um novo pedido enquanto houver outro PENDENTE para a mesma predição.")
    @ApiResponse(responseCode = "201", description = "Pedido de revisão criado", content = @Content(
            schema = @Schema(implementation = RevisaoResponse.class), examples = @ExampleObject(value = EXEMPLO_PEDIDO_PENDENTE)))
    @ApiResponse(responseCode = "400", description = "Motivo ausente ou longo demais", content = @Content(
            schema = @Schema(implementation = ErroResposta.class), examples = @ExampleObject(value = EXEMPLO_ERRO_400_MOTIVO)))
    @ApiResponse(responseCode = "403", description = "Usuário GESTOR ou predição de demanda de outro operador", content = @Content(
            schema = @Schema(implementation = ErroResposta.class), examples = {
            @ExampleObject(name = "Perfil GESTOR", value = EXEMPLO_ERRO_403_GESTOR),
            @ExampleObject(name = "Demanda de outro operador", value = EXEMPLO_ERRO_403_DEMANDA)}))
    @ApiResponse(responseCode = "404", description = "Predição não encontrada", content = @Content(
            schema = @Schema(implementation = ErroResposta.class), examples = @ExampleObject(value = EXEMPLO_ERRO_404_PREDICAO)))
    @ApiResponse(responseCode = "409", description = "Já existe pedido PENDENTE para a predição", content = @Content(
            schema = @Schema(implementation = ErroResposta.class), examples = @ExampleObject(value = EXEMPLO_ERRO_409_PENDENTE)))
    public RevisaoResponse solicitar(@Parameter(description = "Id da predição", example = "12") @PathVariable Long id,
                                     @Valid @RequestBody RevisaoRequest dados,
                                     @AuthenticationPrincipal UsuarioAutenticado usuario) {
        return revisaoService.solicitar(id, dados, usuario);
    }

    @GetMapping("/predicoes/{id}/revisoes")
    @Operation(summary = "Lista os pedidos de revisão de uma predição",
            description = "Mais recentes primeiro. OPERADOR consulta as predições das próprias demandas; GESTOR consulta qualquer uma.")
    @ApiResponse(responseCode = "200", description = "Pedidos de revisão da predição", content = @Content(
            schema = @Schema(implementation = RevisaoResponse.class),
            examples = @ExampleObject(value = "[" + EXEMPLO_PEDIDO_DECIDIDO + "]")))
    @ApiResponse(responseCode = "403", description = "Predição de demanda de outro operador", content = @Content(
            schema = @Schema(implementation = ErroResposta.class), examples = @ExampleObject(value = EXEMPLO_ERRO_403_DEMANDA)))
    @ApiResponse(responseCode = "404", description = "Predição não encontrada", content = @Content(
            schema = @Schema(implementation = ErroResposta.class), examples = @ExampleObject(value = EXEMPLO_ERRO_404_PREDICAO)))
    public List<RevisaoResponse> listarPorPredicao(@Parameter(description = "Id da predição", example = "12") @PathVariable Long id,
                                                   @AuthenticationPrincipal UsuarioAutenticado usuario) {
        return revisaoService.listarPorPredicao(id, usuario);
    }

    @PutMapping("/revisoes/{id}/status")
    @Operation(summary = "Decide um pedido de revisão",
            description = "Somente GESTOR. Aceita APROVADO ou REJEITADO e registra quem decidiu e quando. "
                    + "Um pedido já decidido não pode ser alterado.")
    @ApiResponse(responseCode = "200", description = "Pedido decidido", content = @Content(
            schema = @Schema(implementation = RevisaoResponse.class), examples = @ExampleObject(value = EXEMPLO_PEDIDO_DECIDIDO)))
    @ApiResponse(responseCode = "400", description = "Status ausente ou diferente de APROVADO/REJEITADO", content = @Content(
            schema = @Schema(implementation = ErroResposta.class), examples = @ExampleObject(value = EXEMPLO_ERRO_400_STATUS)))
    @ApiResponse(responseCode = "403", description = "Usuário OPERADOR", content = @Content(
            schema = @Schema(implementation = ErroResposta.class), examples = @ExampleObject(value = EXEMPLO_ERRO_403_OPERADOR)))
    @ApiResponse(responseCode = "404", description = "Pedido de revisão não encontrado", content = @Content(
            schema = @Schema(implementation = ErroResposta.class), examples = @ExampleObject(value = EXEMPLO_ERRO_404_REVISAO)))
    @ApiResponse(responseCode = "409", description = "Pedido já decidido", content = @Content(
            schema = @Schema(implementation = ErroResposta.class), examples = @ExampleObject(value = EXEMPLO_ERRO_409_DECIDIDO)))
    public RevisaoResponse decidir(@Parameter(description = "Id do pedido de revisão", example = "7") @PathVariable Long id,
                                   @Valid @RequestBody StatusRevisaoRequest dados,
                                   @AuthenticationPrincipal UsuarioAutenticado usuario) {
        return revisaoService.decidir(id, dados, usuario);
    }
}
