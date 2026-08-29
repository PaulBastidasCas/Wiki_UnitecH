package com.wiki.wiki_unitec.models.dtos.auth;

public record LoginRequest(
    String email, 
    String password
) {}
