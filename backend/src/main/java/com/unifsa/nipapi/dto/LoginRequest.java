package com.unifsa.nipapi.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public record LoginRequest(
        @Schema(example = "maria@exemplo.com")
        @NotBlank(message = "O e-mail é obrigatório")
        @Email(regexp = ".+@.+\\..+", message = "O e-mail informado é inválido")
        String email,

        @Schema(example = "senhaForte123")
        @NotBlank(message = "A senha é obrigatória")
        String senha
) {
}
