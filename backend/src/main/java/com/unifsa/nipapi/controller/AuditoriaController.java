package com.unifsa.nipapi.controller;

import com.unifsa.nipapi.dto.AuditoriaPredicaoResponse;
import com.unifsa.nipapi.dto.ErroResposta;
import com.unifsa.nipapi.dto.FiltroAuditoriaPredicoes;
import com.unifsa.nipapi.dto.PaginaResponse;
import com.unifsa.nipapi.dto.RegistroOperacaoResponse;
import com.unifsa.nipapi.entity.TipoOperacao;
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
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;

@RestController
@RequestMapping("/auditoria")
@RequiredArgsConstructor
@Tag(name = "Auditoria", description = "Consulta e exportação das predições e trilha das operações. Somente GESTOR.")
@SecurityRequirement(name = OpenApiConfig.ESQUEMA_BEARER)
@ApiResponse(responseCode = "401", description = "Token ausente, inválido ou expirado",
        content = @Content(schema = @Schema(implementation = ErroResposta.class)))
public class AuditoriaController {

    private static final String EXEMPLO_PAGINA = """
            {"itens":[{"id":12,"dataHora":"2026-12-02T19:45:00","resultado":"NAO_RESOLVIDA","resultadoDescricao":"Risco de a reclamação não ser resolvida na mediação","probabilidade":0.7342,"faixaRisco":"ALTO","principaisFatores":[{"atributo":"assunto","contribuicao":0.21},{"atributo":"tipo_plano","contribuicao":-0.12}],"versaoModelo":"1.0.0","usuarioId":1,"usuarioNome":"Maria Souza","demanda":{"id":3,"assunto":"Produto ou Plano >> Cobertura >> Rol de Procedimentos e Cobertura Contratual","naturezaNip":"Assistencial","tipoPlano":"Coletivo Empresarial","registroOperadora":"123456","uf":"PI","dataAbertura":"2026-08-15","formaContatoAns":"Telefone","modalidadeOperadora":"Medicina de Grupo","epocaAdesaoPlano":"POSTERIOR A 1999","tiposCoberturasContratadas":"Ambulatorial + Hospitalar c/ Obstetrícia (A) + (H) + (OB)","ufLocalAtendimento":"PI","excluida":false},"possuiPedidoRevisao":true,"quantidadePedidosRevisao":1,"statusRevisao":"PENDENTE","revisao":{"id":7,"predicaoId":12,"demandaId":3,"usuarioId":1,"usuarioNome":"Maria Souza","motivo":"A operadora já apresentou acordo com o beneficiário; o risco parece superestimado.","status":"PENDENTE","dataSolicitacao":"2026-12-02T20:10:00","decididoPorId":null,"decididoPorNome":null,"dataDecisao":null}},{"id":11,"dataHora":"2026-12-01T10:02:00","resultado":"RESOLVIDA","resultadoDescricao":"Tendência de a reclamação ser resolvida na mediação","probabilidade":0.2210,"faixaRisco":"BAIXO","principaisFatores":[{"atributo":"uf","contribuicao":-0.09}],"versaoModelo":"1.0.0","usuarioId":1,"usuarioNome":"Maria Souza","demanda":{"id":3,"assunto":"Produto ou Plano >> Cobertura >> Rol de Procedimentos e Cobertura Contratual","naturezaNip":"Assistencial","tipoPlano":"Coletivo Empresarial","registroOperadora":"123456","uf":"PI","dataAbertura":"2026-08-15","formaContatoAns":"Telefone","modalidadeOperadora":"Medicina de Grupo","epocaAdesaoPlano":"POSTERIOR A 1999","tiposCoberturasContratadas":"Ambulatorial + Hospitalar c/ Obstetrícia (A) + (H) + (OB)","ufLocalAtendimento":"PI","excluida":true,"excluidaEm":"2026-12-03T11:00:00"},"possuiPedidoRevisao":false,"quantidadePedidosRevisao":0,"statusRevisao":null,"revisao":null}],"pagina":0,"tamanho":20,"totalItens":2,"totalPaginas":1}""";
    private static final String EXEMPLO_ERRO_400 = """
            {"timestamp":"2026-12-03T09:30:00-03:00","status":400,"erro":"Bad Request","mensagem":"O parâmetro 'faixa' aceita apenas BAIXO, MEDIO, ALTO","caminho":"/auditoria/predicoes"}""";
    private static final String EXEMPLO_OPERACOES = """
            {"itens":[{"id":42,"dataHora":"2026-12-03T10:16:00","usuarioId":2,"usuarioNome":"João Lima","operacao":"DECIDIR_REVISAO","entidade":"PEDIDO_REVISAO","entidadeId":7},{"id":41,"dataHora":"2026-12-03T10:15:00","usuarioId":1,"usuarioNome":"Maria Souza","operacao":"PREDIZER","entidade":"PREDICAO","entidadeId":12}],"pagina":0,"tamanho":20,"totalItens":2,"totalPaginas":1}""";
    private static final String EXEMPLO_ERRO_400_OPERACAO = """
            {"timestamp":"2026-12-03T09:30:00-03:00","status":400,"erro":"Bad Request","mensagem":"Valor inválido para o parâmetro 'operacao'. Valores aceitos: CRIAR, ATUALIZAR, EXCLUIR, PREDIZER, SOLICITAR_REVISAO, DECIDIR_REVISAO","caminho":"/auditoria/operacoes"}""";
    private static final String EXEMPLO_CSV = """
            id;data_hora;usuario;assunto;uf;faixa_risco;probabilidade;resultado;versao_modelo;status_revisao
            12;02/12/2026 19:45:00;Maria Souza;Produto ou Plano >> Cobertura >> Rol de Procedimentos e Cobertura Contratual;PI;ALTO;0,7342;NAO_RESOLVIDA;1.0.0;PENDENTE
            11;01/12/2026 10:02:00;Maria Souza;Produto ou Plano >> Cobertura >> Rol de Procedimentos e Cobertura Contratual;PI;BAIXO;0,2210;RESOLVIDA;1.0.0;SEM_PEDIDO
            """;
    private static final String MEDIA_TYPE_CSV = "text/csv";
    private static final String EXEMPLO_ERRO_403 = """
            {"timestamp":"2026-12-03T09:30:00-03:00","status":403,"erro":"Forbidden","mensagem":"Somente usuários com perfil GESTOR podem acessar a auditoria","caminho":"/auditoria/predicoes"}""";

    private final AuditoriaService auditoriaService;

    @GetMapping("/predicoes")
    @Operation(summary = "Lista as predições para auditoria",
            description = "Somente GESTOR. Filtros opcionais e combináveis (período, usuário, faixa e existência de pedido de revisão); "
                    + "ordenação da mais recente para a mais antiga. Cada item traz a predição, o usuário, a demanda (inclusive "
                    + "as excluídas, marcadas com excluida=true) e o pedido de revisão mais recente (campo revisao).")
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
        return auditoriaService.listarPredicoes(
                new FiltroAuditoriaPredicoes(dataInicio, dataFim, usuarioId, faixa, comRevisao), page, size, usuario);
    }

    @GetMapping("/predicoes/exportar")
    @Operation(summary = "Exporta as predições em CSV",
            description = "Somente GESTOR. Aceita os mesmos filtros da listagem, sem paginação: exporta todas as predições "
                    + "encontradas, da mais recente para a mais antiga. Arquivo UTF-8 com BOM e separador ';', pronto para o Excel. "
                    + "Não inclui e-mail nem senha dos usuários.")
    @ApiResponse(responseCode = "200", description = "Arquivo CSV", content = @Content(
            mediaType = MEDIA_TYPE_CSV, schema = @Schema(type = "string", format = "binary"),
            examples = @ExampleObject(value = EXEMPLO_CSV)))
    @ApiResponse(responseCode = "400", description = "Filtro inválido", content = @Content(
            schema = @Schema(implementation = ErroResposta.class), examples = @ExampleObject(value = EXEMPLO_ERRO_400)))
    @ApiResponse(responseCode = "403", description = "Usuário OPERADOR", content = @Content(
            schema = @Schema(implementation = ErroResposta.class), examples = @ExampleObject(value = EXEMPLO_ERRO_403)))
    public ResponseEntity<byte[]> exportarPredicoes(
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
            @AuthenticationPrincipal UsuarioAutenticado usuario) {
        byte[] csv = auditoriaService.exportarPredicoesCsv(
                new FiltroAuditoriaPredicoes(dataInicio, dataFim, usuarioId, faixa, comRevisao), usuario);
        String nomeArquivo = "auditoria-predicoes-" + LocalDate.now() + ".csv";
        return ResponseEntity.ok()
                .contentType(new MediaType("text", "csv", StandardCharsets.UTF_8))
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename(nomeArquivo).build().toString())
                .body(csv);
    }

    @GetMapping("/operacoes")
    @Operation(summary = "Lista as operações registradas",
            description = "Somente GESTOR. Trilha de quem criou, alterou ou excluiu demandas, gerou predições e pediu ou decidiu "
                    + "revisões. Filtros opcionais por período, usuário e operação; da mais recente para a mais antiga.")
    @ApiResponse(responseCode = "200", description = "Página de operações", content = @Content(
            schema = @Schema(implementation = PaginaResponse.class), examples = @ExampleObject(value = EXEMPLO_OPERACOES)))
    @ApiResponse(responseCode = "400", description = "Filtro ou paginação inválidos", content = @Content(
            schema = @Schema(implementation = ErroResposta.class), examples = @ExampleObject(value = EXEMPLO_ERRO_400_OPERACAO)))
    @ApiResponse(responseCode = "403", description = "Usuário OPERADOR", content = @Content(
            schema = @Schema(implementation = ErroResposta.class), examples = @ExampleObject(value = EXEMPLO_ERRO_403)))
    public PaginaResponse<RegistroOperacaoResponse> listarOperacoes(
            @Parameter(description = "Data inicial (inclusiva), formato AAAA-MM-DD", example = "2026-12-01")
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dataInicio,
            @Parameter(description = "Data final (inclusiva), formato AAAA-MM-DD", example = "2026-12-31")
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dataFim,
            @Parameter(description = "Id do usuário que executou a operação", example = "1")
            @RequestParam(required = false) Long usuarioId,
            @Parameter(description = "Tipo de operação")
            @RequestParam(required = false) TipoOperacao operacao,
            @Parameter(description = "Número da página, começando em 0", example = "0")
            @RequestParam(defaultValue = "0") int page,
            @Parameter(description = "Itens por página, de 1 a 200", example = "20")
            @RequestParam(defaultValue = "20") int size,
            @AuthenticationPrincipal UsuarioAutenticado usuario) {
        return auditoriaService.listarOperacoes(dataInicio, dataFim, usuarioId, operacao, page, size, usuario);
    }
}
