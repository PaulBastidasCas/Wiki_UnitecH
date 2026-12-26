package com.wiki.wiki_unitec.validation;

import com.wiki.wiki_unitec.exceptions.BadRequestException;

import java.util.regex.Pattern;

/** El nombre de usuario firma los artículos: tiene que poder leerse. */
public final class Usernames {

    public static final int MAX_LENGTH = 50;

    /** Unicode los considera letras o símbolos, pero se ven como un espacio vacío. */
    private static final String INVISIBLE = "\\u115F\\u1160\\u3164\\uFFA0\\u2800";
    private static final Pattern READABLE = Pattern.compile(
            "(?=.*[\\p{L}\\p{N}])[\\p{L}\\p{M}\\p{N} ._'’\\-&&[^" + INVISIBLE + "]]+");

    private Usernames() {
    }

    public static String check(String value) {
        String username = value.strip();
        if (username.length() > MAX_LENGTH) {
            throw new BadRequestException("El nombre de usuario no puede superar los 50 caracteres");
        }
        if (!READABLE.matcher(username).matches()) {
            throw new BadRequestException(
                    "El nombre de usuario solo puede tener letras, números, espacios, puntos, guiones y apóstrofos");
        }
        return username;
    }
}
