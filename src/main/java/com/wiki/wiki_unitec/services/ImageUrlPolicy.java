package com.wiki.wiki_unitec.services;

import com.wiki.wiki_unitec.exceptions.BadRequestException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.net.URISyntaxException;

/**
 * Solo se aceptan imágenes subidas a nuestra cuenta de Cloudinary. El servidor las descarga al generar un
 * PDF: con cualquier otra URL, un usuario podría hacerle visitar direcciones internas (SSRF).
 */
@Component
public class ImageUrlPolicy {

    private static final String HOST = "res.cloudinary.com";

    private final String pathPrefix;

    public ImageUrlPolicy(@Value("${cloudinary.cloud-name}") String cloudName) {
        this.pathPrefix = "/" + cloudName + "/image/upload/";
    }

    public boolean isAllowed(String url) {
        if (url == null) {
            return false;
        }
        try {
            URI uri = new URI(url);
            return "https".equalsIgnoreCase(uri.getScheme())
                    && HOST.equalsIgnoreCase(uri.getHost())
                    && uri.getPort() == -1
                    && uri.getRawUserInfo() == null
                    && uri.getPath() != null
                    && uri.getPath().startsWith(pathPrefix)
                    && !uri.getPath().contains("..");
        } catch (URISyntaxException ex) {
            return false;
        }
    }

    /** Una imagen ausente es válida. */
    public void check(String url) {
        if (url != null && !url.isBlank() && !isAllowed(url)) {
            throw new BadRequestException("Sube la imagen a la wiki: no se aceptan enlaces a imágenes externas");
        }
    }
}
