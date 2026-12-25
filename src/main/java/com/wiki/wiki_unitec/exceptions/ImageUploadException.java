package com.wiki.wiki_unitec.exceptions;

/** Falló el servicio externo de imágenes. */
public class ImageUploadException extends RuntimeException {
    public ImageUploadException(Throwable cause) {
        super("No se pudo subir la imagen. Inténtalo de nuevo.", cause);
    }
}
