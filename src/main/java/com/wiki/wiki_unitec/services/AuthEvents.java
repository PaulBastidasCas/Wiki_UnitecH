package com.wiki.wiki_unitec.services;

/** Los correos se envían al confirmarse la transacción: si algo falla, nadie recibe un código que no existe. */
public final class AuthEvents {

    private AuthEvents() {}

    public record VerificationCodeIssued(String email, String code) {}

    public record AccountVerified(String email, String username) {}

    public record PasswordResetRequested(String email, String token) {}
}
