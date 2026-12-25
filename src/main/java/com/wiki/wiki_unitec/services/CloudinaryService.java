package com.wiki.wiki_unitec.services;

import com.cloudinary.Cloudinary;
import com.cloudinary.utils.ObjectUtils;
import com.wiki.wiki_unitec.exceptions.BadRequestException;
import com.wiki.wiki_unitec.exceptions.ImageUploadException;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Map;

@Service
public class CloudinaryService {

    private final Cloudinary cloudinary;

    public CloudinaryService(Cloudinary cloudinary) {
        this.cloudinary = cloudinary;
    }

    public String uploadImage(MultipartFile file) {
        try {
            byte[] bytes = file.getBytes();
            if (!isSupportedImage(bytes)) {
                throw new BadRequestException("El archivo debe ser una imagen JPG, PNG, GIF o WebP");
            }
            Map<?, ?> result = cloudinary.uploader().upload(bytes, ObjectUtils.asMap("resource_type", "image"));
            return result.get("secure_url").toString();
        } catch (BadRequestException ex) {
            throw ex;
        } catch (IOException | RuntimeException ex) {
            // El SDK de Cloudinary informa los errores de su API como RuntimeException.
            throw new ImageUploadException(ex);
        }
    }

    /** Mira los primeros bytes: la extensión y el Content-Type los elige quien sube el archivo. */
    static boolean isSupportedImage(byte[] b) {
        return startsWith(b, 0, new byte[]{(byte) 0xFF, (byte) 0xD8, (byte) 0xFF})
                || startsWith(b, 0, new byte[]{(byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n'})
                || startsWith(b, 0, ascii("GIF87a"))
                || startsWith(b, 0, ascii("GIF89a"))
                || (startsWith(b, 0, ascii("RIFF")) && startsWith(b, 8, ascii("WEBP")));
    }

    private static byte[] ascii(String text) {
        return text.getBytes(StandardCharsets.US_ASCII);
    }

    private static boolean startsWith(byte[] data, int offset, byte[] expected) {
        if (data.length < offset + expected.length) {
            return false;
        }
        for (int i = 0; i < expected.length; i++) {
            if (data[offset + i] != expected[i]) {
                return false;
            }
        }
        return true;
    }
}
