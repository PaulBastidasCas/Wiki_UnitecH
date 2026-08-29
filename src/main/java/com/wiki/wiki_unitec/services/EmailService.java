package com.wiki.wiki_unitec.services;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class EmailService {

    @Value("${app.frontend.url}")
    private String frontendUrl;

    @Value("${brevo.api.key}")
    private String brevoApiKey;

    @Value("${brevo.sender.email}")
    private String fromEmail;

    private final RestTemplate restTemplate = new RestTemplate();

    private void enviarPorApi(String destino, String asunto, String htmlCuerpo) {
        String url = "https://api.brevo.com/v3/smtp/email";
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.set("api-key", brevoApiKey);
        headers.set("accept", MediaType.APPLICATION_JSON_VALUE);

        Map<String, Object> body = new HashMap<>();
        Map<String, String> sender = new HashMap<>();
        sender.put("email", fromEmail);
        sender.put("name", "Wiki Unitec");
        body.put("sender", sender);
        
        Map<String, String> to = new HashMap<>();
        to.put("email", destino);
        body.put("to", List.of(to));
        body.put("subject", asunto);
        body.put("htmlContent", htmlCuerpo);

        try {
            restTemplate.exchange(url, HttpMethod.POST, new HttpEntity<>(body, headers), String.class);
        } catch (Exception ex) {
            System.err.println("Error enviando correo a " + destino + ": " + ex.getMessage());
        }
    }

    @Async("emailExecutor")
    public void enviarCodigoVerificacion(String destino, String codigo) {
        String asunto = "Código de Verificación - Wiki Unitec";
        String cuerpo = "<div style='font-family: Arial; padding: 20px;'>"
                + "<h2>Verifica tu correo electrónico</h2>"
                + "<p>Tu código de verificación es:</p>"
                + "<h1 style='color: #007bff; letter-spacing: 5px;'>" + codigo + "</h1>"
                + "<p>Este código expira en 15 minutos.</p></div>";
        enviarPorApi(destino, asunto, cuerpo);
    }

    @Async("emailExecutor")
    public void enviarCorreoBienvenida(String destino, String nombre) {
        String asunto = "¡Bienvenido a Wiki Unitec!";
        String cuerpo = "<div style='font-family: Arial; padding: 20px;'>"
                + "<h2>Hola " + nombre + ",</h2>"
                + "<p>Tu cuenta ha sido verificada exitosamente. Ya puedes acceder a la plataforma.</p></div>";
        enviarPorApi(destino, asunto, cuerpo);
    }

    @Async("emailExecutor")
    public void enviarCorreoRecuperacion(String destino, String token) {
        String asunto = "Recuperación de Contraseña - Wiki Unitec";
        String cuerpo = "<div style='font-family: Arial; padding: 20px;'>"
                + "<h2>Restablecer contraseña</h2>"
                + "<p>Has solicitado restablecer tu contraseña. Haz clic en el enlace:</p>"
                + "<a href='" + frontendUrl + "/reset-password?token=" + token + "' style='background: #007bff; color: white; padding: 10px 20px; text-decoration: none; border-radius: 5px; display: inline-block;'>Cambiar Contraseña</a></div>";
        enviarPorApi(destino, asunto, cuerpo);
    }
}