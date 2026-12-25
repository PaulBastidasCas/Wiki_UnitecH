package com.wiki.wiki_unitec.exceptions;

/** Error del cliente cuyo mensaje se puede mostrar tal cual. */
public class BadRequestException extends RuntimeException {
    public BadRequestException(String message) {
        super(message);
    }
}
