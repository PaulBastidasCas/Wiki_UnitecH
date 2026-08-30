package com.wiki.wiki_unitec.controllers;

import com.wiki.wiki_unitec.services.EmailService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/emails")
public class EmailController {

    private final EmailService emailService;

    public EmailController(EmailService emailService) {
        this.emailService = emailService;
    }

    @PostMapping("/recover-password")
    public ResponseEntity<Map<String, String>> recoverPassword(@RequestBody Map<String, String> request) {
        String email = request.get("email");
        
        if (email == null || email.isBlank()) {
            throw new IllegalArgumentException("El correo es obligatorio"); 
        }
        
        String resetToken = UUID.randomUUID().toString();
        emailService.enviarCorreoRecuperacion(email, resetToken);
        
        return ResponseEntity.ok(Map.of("message", "Si el correo está registrado, recibirás un enlace de recuperación."));
    }
}