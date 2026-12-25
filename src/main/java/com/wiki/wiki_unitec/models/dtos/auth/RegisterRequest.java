package com.wiki.wiki_unitec.models.dtos.auth;

import com.wiki.wiki_unitec.validation.ValidPassword;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RegisterRequest(
    @NotBlank(message = "El nombre de usuario es obligatorio")
    @Size(max = 50, message = "El nombre de usuario no puede superar los 50 caracteres")
    String username,

    @NotBlank(message = "El correo electrónico es obligatorio")
    @Email(message = "El correo electrónico no es válido")
    @Size(max = 100, message = "El correo no puede superar los 100 caracteres")
    String email,

    @ValidPassword
    String password
) {}
