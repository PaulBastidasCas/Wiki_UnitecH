package com.wiki.wiki_unitec.services;

import com.wiki.wiki_unitec.security.SecurityConfig;
import org.springframework.security.core.Authentication;

/** Quién hace la petición. {@link #ANONYMOUS} si no hay sesión. */
public record Actor(String email, boolean admin) {

    public static final Actor ANONYMOUS = new Actor(null, false);

    public static Actor from(Authentication authentication) {
        if (authentication == null) {
            return ANONYMOUS;
        }
        boolean admin = authentication.getAuthorities().stream()
                .anyMatch(a -> ("ROLE_" + SecurityConfig.ADMIN).equals(a.getAuthority()));
        return new Actor(authentication.getName(), admin);
    }
}
