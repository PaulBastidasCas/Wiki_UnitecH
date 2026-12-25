package com.wiki.wiki_unitec.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Date;
import java.util.Optional;

@Service
public class JwtService {

    private static final String ROLE_CLAIM = "rol";
    private static final String VERSION_CLAIM = "ver";

    private final SecretKey key;
    private final Duration ttl;

    /** Datos de un token cuya firma y vencimiento ya se comprobaron. */
    public record TokenInfo(String email, int version) {}

    public JwtService(@Value("${jwt.secret}") String secret,
                      @Value("${jwt.expiration-minutes:1440}") long expirationMinutes) {
        // hmacShaKeyFor rechaza claves de menos de 32 bytes: la aplicación no arranca con una clave débil.
        this.key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.ttl = Duration.ofMinutes(expirationMinutes);
    }

    public String generateToken(AppUserPrincipal user) {
        String role = user.getAuthorities().iterator().next().getAuthority().replace("ROLE_", "");
        long now = System.currentTimeMillis();

        return Jwts.builder()
                .claim(ROLE_CLAIM, role)
                .claim(VERSION_CLAIM, user.getTokenVersion())
                .subject(user.getUsername())
                .issuedAt(new Date(now))
                .expiration(new Date(now + ttl.toMillis()))
                .signWith(key)
                .compact();
    }

    /** Vacío si el token está vencido, alterado, mal formado o es anterior a este esquema. */
    public Optional<TokenInfo> parse(String token) {
        try {
            Claims claims = Jwts.parser().verifyWith(key).build().parseSignedClaims(token).getPayload();
            Integer version = claims.get(VERSION_CLAIM, Integer.class);
            if (claims.getSubject() == null || version == null) {
                return Optional.empty();
            }
            return Optional.of(new TokenInfo(claims.getSubject(), version));
        } catch (JwtException | IllegalArgumentException ex) {
            return Optional.empty();
        }
    }
}
