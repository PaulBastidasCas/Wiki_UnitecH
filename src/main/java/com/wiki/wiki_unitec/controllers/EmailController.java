package com.wiki.wiki_unitec.controllers;

import com.wiki.wiki_unitec.models.VerificationCode;
import com.wiki.wiki_unitec.repositories.VerificationCodeRepository;
import com.wiki.wiki_unitec.services.EmailService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.Map;

@RestController
@RequestMapping("/api/emails")
public class EmailController {

    private final EmailService emailService;
    private final VerificationCodeRepository codeRepository;

    public EmailController(EmailService emailService, VerificationCodeRepository codeRepository) {
        this.emailService = emailService;
        this.codeRepository = codeRepository;
    }

    @PostMapping("/recover-password")
    public ResponseEntity<Map<String, String>> recoverPassword(@RequestBody Map<String, String> request) {
        String email = request.get("email");

        if (email == null || email.isBlank()) {
            throw new IllegalArgumentException("El correo electrónico es obligatorio.");
        }

        String token = String.format("%06d", new java.util.Random().nextInt(999999));

        VerificationCode recoveryCode = new VerificationCode();
        recoveryCode.setEmail(email);
        recoveryCode.setCode(token);
        recoveryCode.setExpiresAt(LocalDateTime.now().plusHours(1));
        recoveryCode.setUsed(false);
        codeRepository.save(recoveryCode);

        emailService.enviarCorreoRecuperacion(email, token);

        return ResponseEntity.ok(Map.of("message", "Correo de recuperación enviado con éxito."));
    }
}