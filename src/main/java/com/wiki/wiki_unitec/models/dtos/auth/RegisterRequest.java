package com.wiki.wiki_unitec.models.dtos.auth;

public record RegisterRequest(
    String username, 
    String email, 
    String password
) {}