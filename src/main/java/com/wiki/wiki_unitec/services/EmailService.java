package com.wiki.wiki_unitec.services;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.HtmlUtils;

import java.time.Duration;
import java.util.List;
import java.util.Map;

@Service
public class EmailService {

    private static final Logger log = LoggerFactory.getLogger(EmailService.class);
    private static final String BREVO_URL = "https://api.brevo.com/v3/smtp/email";

    private final String frontendUrl;
    private final String apiKey;
    private final String senderEmail;
    private final String senderName;
    private final RestTemplate restTemplate;

    public EmailService(@Value("${app.frontend.url}") String frontendUrl,
                        @Value("${brevo.api.key}") String apiKey,
                        @Value("${brevo.sender.email}") String senderEmail,
                        @Value("${brevo.sender.name}") String senderName) {
        this.frontendUrl = frontendUrl;
        this.apiKey = apiKey;
        this.senderEmail = senderEmail;
        this.senderName = senderName;

        SimpleClientHttpRequestFactory timeouts = new SimpleClientHttpRequestFactory();
        timeouts.setConnectTimeout(Duration.ofSeconds(5));
        timeouts.setReadTimeout(Duration.ofSeconds(10));
        this.restTemplate = new RestTemplate(timeouts);
    }

    @Async("emailExecutor")
    @TransactionalEventListener
    public void onVerificationCode(AuthEvents.VerificationCodeIssued event) {
        send(event.email(), "Código de Verificación - Wiki Unitec", """
                <h2>Verifica tu correo electrónico</h2>
                <p>Tu código de verificación es:</p>
                <h1 style='color: #007bff; letter-spacing: 5px;'>%s</h1>
                <p>Este código expira en 15 minutos.</p>""".formatted(event.code()));
    }

    @Async("emailExecutor")
    @TransactionalEventListener
    public void onAccountVerified(AuthEvents.AccountVerified event) {
        // El nombre lo escribe el usuario: sin escaparlo podría inyectar HTML en el correo.
        send(event.email(), "¡Bienvenido a Wiki Unitec!", """
                <h2>Hola %s,</h2>
                <p>Tu cuenta ha sido verificada exitosamente. Ya puedes acceder a la plataforma.</p>"""
                .formatted(HtmlUtils.htmlEscape(event.username())));
    }

    @Async("emailExecutor")
    @TransactionalEventListener
    public void onPasswordReset(AuthEvents.PasswordResetRequested event) {
        send(event.email(), "Recuperación de Contraseña - Wiki Unitec", """
                <h2>Restablecer contraseña</h2>
                <p>Has solicitado restablecer tu contraseña. Haz clic en el enlace:</p>
                <a href='%s/reset-password?token=%s' style='background: #007bff; color: white; padding: 10px 20px; \
                text-decoration: none; border-radius: 5px; display: inline-block;'>Cambiar Contraseña</a>
                <p>El enlace expira en 1 hora. Si no lo pediste, ignora este correo.</p>"""
                .formatted(frontendUrl, event.token()));
    }

    private void send(String to, String subject, String content) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.setAccept(List.of(MediaType.APPLICATION_JSON));
        headers.set("api-key", apiKey);

        Map<String, Object> body = Map.of(
                "sender", Map.of("email", senderEmail, "name", senderName),
                "to", List.of(Map.of("email", to)),
                "subject", subject,
                "htmlContent", "<div style='font-family: Arial; padding: 20px;'>" + content + "</div>");
        try {
            restTemplate.exchange(BREVO_URL, HttpMethod.POST, new HttpEntity<>(body, headers), String.class);
        } catch (RuntimeException ex) {
            log.error("No se pudo enviar el correo '{}'", subject, ex);
        }
    }
}
