package com.wiki.wiki_unitec.security;

import org.junit.jupiter.api.Test;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JwtServiceTest {

    private static final String SECRET = "clave-solo-para-pruebas-de-mas-de-32-caracteres";

    private final AppUserPrincipal user = new AppUserPrincipal("ana@example.com", "hash", true, 7,
            List.of(new SimpleGrantedAuthority("ROLE_USER")));

    @Test
    void roundTrip() {
        JwtService service = new JwtService(SECRET, 60);
        assertThat(service.parse(service.generateToken(user)))
                .contains(new JwtService.TokenInfo("ana@example.com", 7));
    }

    @Test
    void rejectsExpiredForeignAndMalformedTokens() {
        JwtService service = new JwtService(SECRET, 60);
        String expired = new JwtService(SECRET, -1).generateToken(user);
        String foreign = new JwtService(SECRET + "x", 60).generateToken(user);

        assertThat(service.parse(expired)).isEmpty();
        assertThat(service.parse(foreign)).isEmpty();
        assertThat(service.parse("basura")).isEmpty();
        assertThat(service.parse("")).isEmpty();
    }

    @Test
    void refusesAWeakSecret() {
        assertThatThrownBy(() -> new JwtService("corta", 60)).isInstanceOf(RuntimeException.class);
    }
}
