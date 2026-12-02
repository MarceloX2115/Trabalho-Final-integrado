package com.unifsa.nipapi.controller;

import com.unifsa.nipapi.dto.ErroResposta;
import com.unifsa.nipapi.dto.UsuarioResponse;
import com.unifsa.nipapi.security.OpenApiConfig;
import com.unifsa.nipapi.security.UsuarioAutenticado;
import com.unifsa.nipapi.service.UsuarioService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/usuarios")
@RequiredArgsConstructor
@Tag(name = "Usuários", description = "Exigem login")
@SecurityRequirement(name = OpenApiConfig.ESQUEMA_BEARER)
@ApiResponse(responseCode = "401", description = "Token ausente, inválido ou expirado",
        content = @Content(schema = @Schema(implementation = ErroResposta.class)))
public class UsuarioController {

    private final UsuarioService usuarioService;

    @GetMapping("/me")
    @Operation(summary = "Retorna os dados do usuário logado")
    @ApiResponse(responseCode = "200", description = "Dados do usuário logado")
    public UsuarioResponse usuarioLogado(@AuthenticationPrincipal UsuarioAutenticado usuarioAutenticado) {
        return usuarioService.buscarPorId(usuarioAutenticado.id());
    }

    @GetMapping
    @PreAuthorize("hasRole('GESTOR')")
    @Operation(summary = "Lista todos os usuários (somente GESTOR)")
    @ApiResponse(responseCode = "200", description = "Lista de usuários")
    @ApiResponse(responseCode = "403", description = "Perfil sem permissão",
            content = @Content(schema = @Schema(implementation = ErroResposta.class)))
    public List<UsuarioResponse> listar() {
        return usuarioService.listarTodos();
    }
}
