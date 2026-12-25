package com.wiki.wiki_unitec.security;

import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.User;

import java.util.Collection;

/** Usuario autenticado. {@code tokenVersion} permite invalidar todos sus JWT de una vez. */
public class AppUserPrincipal extends User {

    private final int tokenVersion;

    public AppUserPrincipal(String email, String passwordHash, boolean active, int tokenVersion,
                            Collection<? extends GrantedAuthority> authorities) {
        super(email, passwordHash, active, true, true, true, authorities);
        this.tokenVersion = tokenVersion;
    }

    public int getTokenVersion() {
        return tokenVersion;
    }
}
