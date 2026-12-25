package com.wiki.wiki_unitec.models.dtos.auth;

import jakarta.validation.constraints.NotBlank;

public record LoginRequest(
    @NotBlank(message = "El correo electrónico es obligatorio")
    String email,

    @NotBlank(message = "La contraseña es obligatoria")
    String password
) {}
