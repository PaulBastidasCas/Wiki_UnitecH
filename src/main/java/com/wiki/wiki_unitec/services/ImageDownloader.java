package com.wiki.wiki_unitec.services;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Optional;

/** Descarga imágenes permitidas con límites de tiempo y tamaño, y sin seguir redirecciones. */
@Component
public class ImageDownloader {

    private static final Logger log = LoggerFactory.getLogger(ImageDownloader.class);
    private static final int MAX_BYTES = 10 * 1024 * 1024;

    private final ImageUrlPolicy policy;
    private final HttpClient client = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(3))
            .followRedirects(HttpClient.Redirect.NEVER)
            .build();

    public ImageDownloader(ImageUrlPolicy policy) {
        this.policy = policy;
    }

    public Optional<byte[]> download(String url) {
        if (!policy.isAllowed(url)) {
            log.warn("Imagen omitida: su URL no pertenece a la cuenta de Cloudinary");
            return Optional.empty();
        }
        HttpRequest request = HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(5)).build();
        try {
            HttpResponse<InputStream> response = client.send(request, HttpResponse.BodyHandlers.ofInputStream());
            try (InputStream body = response.body()) {
                if (response.statusCode() != 200) {
                    log.warn("Imagen omitida: Cloudinary respondió {}", response.statusCode());
                    return Optional.empty();
                }
                byte[] bytes = body.readNBytes(MAX_BYTES + 1);
                return bytes.length > MAX_BYTES ? Optional.empty() : Optional.of(bytes);
            }
        } catch (IOException ex) {
            log.warn("Imagen omitida: no se pudo descargar ({})", ex.toString());
            return Optional.empty();
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            return Optional.empty();
        }
    }
}
