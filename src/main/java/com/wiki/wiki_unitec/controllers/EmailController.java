package com.wiki.wiki_unitec.controllers;

import com.wiki.wiki_unitec.models.dtos.auth.EmailRequest;
import com.wiki.wiki_unitec.security.RateLimiter;
import com.wiki.wiki_unitec.services.AuthService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Duration;
import java.util.Locale;
import java.util.Map;

@RestController
@RequestMapping("/api/emails")
public class EmailController {

    private final AuthService authService;
    private final RateLimiter rateLimiter;

    public EmailController(AuthService authService, RateLimiter rateLimiter) {
        this.authService = authService;
        this.rateLimiter = rateLimiter;
    }

    @PostMapping("/recover-password")
    public ResponseEntity<Map<String, String>> recoverPassword(@Valid @RequestBody EmailRequest request,
                                                               HttpServletRequest http) {
        rateLimiter.check("recuperar-ip", http.getRemoteAddr(), 60, Duration.ofMinutes(15));
        rateLimiter.check("recuperar", request.email().strip().toLowerCase(Locale.ROOT), 3, Duration.ofMinutes(15));

        authService.requestPasswordReset(request.email());
        return ResponseEntity.ok(Map.of("message",
                "Si el correo está registrado, recibirás un enlace para restablecer tu contraseña."));
    }
}
