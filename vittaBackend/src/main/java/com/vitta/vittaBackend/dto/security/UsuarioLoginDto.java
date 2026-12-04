package com.vitta.vittaBackend.dto.security;

import jakarta.validation.constraints.NotBlank;

public record UsuarioLoginDto(
        @NotBlank(message = "O e-mail é obrigatório.")
        String email,
        @NotBlank(message = "A senha é obrigatória.")
        String senha
) {
}
