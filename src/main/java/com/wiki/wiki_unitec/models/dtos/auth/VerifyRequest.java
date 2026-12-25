package com.wiki.wiki_unitec.models.dtos.auth;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record VerifyRequest(
    @NotBlank(message = "El correo electrónico es obligatorio")
    String email,

    @NotBlank(message = "El código es obligatorio")
    @Pattern(regexp = "\\d{6}", message = "El código debe tener 6 dígitos")
    String code
) {}
