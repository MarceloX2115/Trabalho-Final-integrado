package com.unifsa.nipapi.controller;

import com.unifsa.nipapi.dto.AuditoriaPredicaoResponse;
import com.unifsa.nipapi.dto.ErroResposta;
import com.unifsa.nipapi.dto.PaginaResponse;
import com.unifsa.nipapi.security.OpenApiConfig;
import com.unifsa.nipapi.security.UsuarioAutenticado;
import com.unifsa.nipapi.service.AuditoriaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

@RestController
@RequestMapping("/auditoria")
@RequiredArgsConstructor
@Tag(name = "Auditoria", description = "Consulta das predições registradas. Somente GESTOR.")
@SecurityRequirement(name = OpenApiConfig.ESQUEMA_BEARER)
@ApiResponse(responseCode = "401", description = "Token ausente, inválido ou expirado",
        content = @Content(schema = @Schema(implementation = ErroResposta.class)))
public class AuditoriaController {

    private static final String EXEMPLO_PAGINA = """
            {"itens":[{"id":12,"dataHora":"2026-12-02T19:45:00","resultado":"NAO_RESOLVIDA","resultadoDescricao":"Risco de a reclamação não ser resolvida na mediação","probabilidade":0.7342,"faixaRisco":"ALTO","principaisFatores":[{"atributo":"assunto","contribuicao":0.21},{"atributo":"tipo_plano","contribuicao":-0.12}],"versaoModelo":"1.0.0","usuarioId":1,"usuarioNome":"Maria Souza","demanda":{"id":3,"assunto":"Cobertura de exame","naturezaNip":"Assistencial","tipoPlano":"Coletivo empresarial","registroOperadora":"123456","uf":"PI","dataAbertura":"2026-08-15","formaContatoAns":"Central de atendimento telefônico","modalidadeOperadora":"Medicina de grupo","epocaAdesaoPlano":"Posterior à Lei 9.656/98","tiposCoberturasContratadas":"Ambulatorial + Hospitalar com obstetrícia","ufLocalAtendimento":"PI"},"possuiPedidoRevisao":true,"quantidadePedidosRevisao":1,"statusRevisao":"PENDENTE","revisao":{"id":7,"predicaoId":12,"demandaId":3,"usuarioId":1,"usuarioNome":"Maria Souza","motivo":"A operadora já apresentou acordo com o beneficiário; o risco parece superestimado.","status":"PENDENTE","dataSolicitacao":"2026-12-02T20:10:00","decididoPorId":null,"decididoPorNome":null,"dataDecisao":null}},{"id":11,"dataHora":"2026-12-01T10:02:00","resultado":"RESOLVIDA","resultadoDescricao":"Tendência de a reclamação ser resolvida na mediação","probabilidade":0.2210,"faixaRisco":"BAIXO","principaisFatores":[{"atributo":"uf","contribuicao":-0.09}],"versaoModelo":"1.0.0","usuarioId":1,"usuarioNome":"Maria Souza","demanda":{"id":3,"assunto":"Cobertura de exame","naturezaNip":"Assistencial","tipoPlano":"Coletivo empresarial","registroOperadora":"123456","uf":"PI","dataAbertura":"2026-08-15","formaContatoAns":"Central de atendimento telefônico","modalidadeOperadora":"Medicina de grupo","epocaAdesaoPlano":"Posterior à Lei 9.656/98","tiposCoberturasContratadas":"Ambulatorial + Hospitalar com obstetrícia","ufLocalAtendimento":"PI"},"possuiPedidoRevisao":false,"quantidadePedidosRevisao":0,"statusRevisao":null,"revisao":null}],"pagina":0,"tamanho":20,"totalItens":2,"totalPaginas":1}""";
    private static final String EXEMPLO_ERRO_400 = """
            {"timestamp":"2026-12-03T09:30:00-03:00","status":400,"erro":"Bad Request","mensagem":"O parâmetro 'faixa' aceita apenas BAIXO, MEDIO, ALTO","caminho":"/auditoria/predicoes"}""";
    private static final String EXEMPLO_ERRO_403 = """
            {"timestamp":"2026-12-03T09:30:00-03:00","status":403,"erro":"Forbidden","mensagem":"Somente usuários com perfil GESTOR podem acessar a auditoria","caminho":"/auditoria/predicoes"}""";

    private final AuditoriaService auditoriaService;

    @GetMapping("/predicoes")
    @Operation(summary = "Lista as predições para auditoria",
            description = "Somente GESTOR. Filtros opcionais e combináveis (período, usuário, faixa e existência de pedido de revisão); ordenação da mais recente para a mais antiga. "
                    + "Cada item traz a predição, o usuário, a demanda e o pedido de revisão mais recente (campo revisao).")
    @ApiResponse(responseCode = "200", description = "Página de predições", content = @Content(
            schema = @Schema(implementation = PaginaResponse.class), examples = @ExampleObject(value = EXEMPLO_PAGINA)))
    @ApiResponse(responseCode = "400", description = "Filtro ou paginação inválidos", content = @Content(
            schema = @Schema(implementation = ErroResposta.class), examples = @ExampleObject(value = EXEMPLO_ERRO_400)))
    @ApiResponse(responseCode = "403", description = "Usuário OPERADOR", content = @Content(
            schema = @Schema(implementation = ErroResposta.class), examples = @ExampleObject(value = EXEMPLO_ERRO_403)))
    public PaginaResponse<AuditoriaPredicaoResponse> listarPredicoes(
            @Parameter(description = "Data inicial (inclusiva), formato AAAA-MM-DD", example = "2026-12-01")
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dataInicio,
            @Parameter(description = "Data final (inclusiva), formato AAAA-MM-DD", example = "2026-12-31")
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dataFim,
            @Parameter(description = "Id do usuário que gerou a predição", example = "1")
            @RequestParam(required = false) Long usuarioId,
            @Parameter(description = "Faixa de risco", schema = @Schema(allowableValues = {"BAIXO", "MEDIO", "ALTO"}))
            @RequestParam(required = false) String faixa,
            @Parameter(description = "true: só predições com pedido de revisão; false: só sem pedido")
            @RequestParam(required = false) Boolean comRevisao,
            @Parameter(description = "Número da página, começando em 0", example = "0")
            @RequestParam(defaultValue = "0") int page,
            @Parameter(description = "Itens por página, de 1 a 200", example = "20")
            @RequestParam(defaultValue = "20") int size,
            @AuthenticationPrincipal UsuarioAutenticado usuario) {
        return auditoriaService.listarPredicoes(dataInicio, dataFim, usuarioId, faixa, comRevisao, page, size, usuario);
    }
}
