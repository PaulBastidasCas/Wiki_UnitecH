package com.wiki.wiki_unitec.controllers;

import com.wiki.wiki_unitec.models.dtos.auth.AuthResponse;
import com.wiki.wiki_unitec.models.dtos.auth.LoginRequest;
import com.wiki.wiki_unitec.models.dtos.auth.RegisterRequest;
import com.wiki.wiki_unitec.models.dtos.auth.VerifyRequest;
import com.wiki.wiki_unitec.services.AuthService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/register")
    public ResponseEntity<Map<String, String>> register(@RequestBody RegisterRequest request) {
        return ResponseEntity.ok(Map.of("message", authService.register(request)));
    }

    @PostMapping("/verify")
    public ResponseEntity<Map<String, String>> verify(@RequestBody VerifyRequest request) {
        return ResponseEntity.ok(Map.of("message", authService.verify(request)));
    }

    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(@RequestBody LoginRequest request) {
        return ResponseEntity.ok(authService.login(request));
    }

    @PostMapping("/reset-password")
    public ResponseEntity<Map<String, String>> resetPassword(@RequestBody Map<String, String> request) {
        String token = request.get("token");
        String newPassword = request.get("newPassword");
        
        authService.resetPassword(token, newPassword);
        
        return ResponseEntity.ok(Map.of("message", "Contraseña restablecida correctamente"));
    }
}