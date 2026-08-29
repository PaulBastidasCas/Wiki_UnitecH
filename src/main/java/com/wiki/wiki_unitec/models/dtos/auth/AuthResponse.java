package com.wiki.wiki_unitec.models.dtos.auth;

public record AuthResponse(
    String token,
    String username,
    String role
) {}