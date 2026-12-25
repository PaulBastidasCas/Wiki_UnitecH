package com.wiki.wiki_unitec.models.dtos.auth;

import com.wiki.wiki_unitec.validation.ValidPassword;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ResetPasswordRequest(
    @NotBlank(message = "Falta el token de recuperación")
    @Size(max = 100, message = "El token de recuperación no es válido")
    String token,

    @ValidPassword
    String newPassword
) {}
