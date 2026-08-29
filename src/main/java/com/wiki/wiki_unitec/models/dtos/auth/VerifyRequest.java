package com.wiki.wiki_unitec.models.dtos.auth;

public record VerifyRequest(
    String email, 
    String code
) {}
