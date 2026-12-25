package com.wiki.wiki_unitec.controllers;

import com.wiki.wiki_unitec.models.dtos.auth.AuthResponse;
import com.wiki.wiki_unitec.models.dtos.auth.EmailRequest;
import com.wiki.wiki_unitec.models.dtos.auth.LoginRequest;
import com.wiki.wiki_unitec.models.dtos.auth.RegisterRequest;
import com.wiki.wiki_unitec.models.dtos.auth.ResetPasswordRequest;
import com.wiki.wiki_unitec.models.dtos.auth.VerifyRequest;
import com.wiki.wiki_unitec.security.RateLimiter;
import com.wiki.wiki_unitec.services.AuthService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.security.Principal;
import java.time.Duration;
import java.util.Locale;
import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private static final Duration WINDOW = Duration.ofMinutes(15);
    // Amplio a propósito: en la universidad muchas personas comparten la misma IP.
    private static final int PER_IP = 200;

    private final AuthService authService;
    private final RateLimiter rateLimiter;

    public AuthController(AuthService authService, RateLimiter rateLimiter) {
        this.authService = authService;
        this.rateLimiter = rateLimiter;
    }

    @PostMapping("/register")
    public ResponseEntity<Map<String, String>> register(@Valid @RequestBody RegisterRequest request,
                                                        HttpServletRequest http) {
        rateLimiter.check("registro-ip", http.getRemoteAddr(), 30, WINDOW);
        return ResponseEntity.ok(Map.of("message", authService.register(request)));
    }

    @PostMapping("/verify")
    public ResponseEntity<Map<String, String>> verify(@Valid @RequestBody VerifyRequest request,
                                                      HttpServletRequest http) {
        rateLimiter.check("verificar-ip", http.getRemoteAddr(), PER_IP, WINDOW);
        return ResponseEntity.ok(Map.of("message", authService.verify(request)));
    }

    @PostMapping("/resend-verification")
    public ResponseEntity<Map<String, String>> resendVerification(@Valid @RequestBody EmailRequest request,
                                                                  HttpServletRequest http) {
        rateLimiter.check("reenviar-ip", http.getRemoteAddr(), PER_IP, WINDOW);
        rateLimiter.check("reenviar", normalize(request.email()), 3, WINDOW);
        return ResponseEntity.ok(Map.of("message", authService.resendVerification(request.email())));
    }

    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest request, HttpServletRequest http) {
        String ip = http.getRemoteAddr();
        rateLimiter.check("login-ip", ip, PER_IP, WINDOW);
        rateLimiter.check("login", normalize(request.email()) + '|' + ip, 10, WINDOW);
        return ResponseEntity.ok(authService.login(request));
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(Principal principal) {
        authService.logout(principal.getName());
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/reset-password")
    public ResponseEntity<Map<String, String>> resetPassword(@Valid @RequestBody ResetPasswordRequest request,
                                                             HttpServletRequest http) {
        rateLimiter.check("restablecer-ip", http.getRemoteAddr(), PER_IP, WINDOW);
        authService.resetPassword(request);
        return ResponseEntity.ok(Map.of("message", "Contraseña restablecida correctamente"));
    }

    private static String normalize(String email) {
        return email.strip().toLowerCase(Locale.ROOT);
    }
}
