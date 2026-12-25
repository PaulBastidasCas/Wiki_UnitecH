package com.wiki.wiki_unitec.models;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/** Nunca se devuelve en una respuesta: contiene el hash de la contraseña. Usa UserResponse o AuthorResponse. */
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "users")
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Integer id;

    @Column(name = "username", length = 50, unique = true, nullable = false)
    private String userName;

    @Column(name = "email", length = 100, unique = true, nullable = false)
    private String email;

    @Column(name = "password", length = 255, nullable = false)
    private String password;

    @Column(name = "profile_picture_url", length = 500)
    private String profilePictureUrl;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "role_id", nullable = false)
    private Rol role;

    @Column(name = "is_active")
    private Boolean isActive = true;

    @Column(name = "email_verified", nullable = false)
    private boolean emailVerified = false;

    /** Va dentro del JWT. Al incrementarla dejan de servir todos los tokens emitidos antes. */
    @Column(name = "token_version", nullable = false)
    private int tokenVersion = 0;

    @Column(name = "deactivated_at", insertable = false, updatable = false)
    private LocalDateTime deactivatedAt;

    @Column(name = "created_at", insertable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", insertable = false, updatable = false)
    private LocalDateTime updateAt;

    public void revokeTokens() {
        tokenVersion++;
    }
}
