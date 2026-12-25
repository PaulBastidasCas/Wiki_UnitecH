package com.wiki.wiki_unitec.models.dtos.user;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.wiki.wiki_unitec.models.User;

import java.time.LocalDateTime;

/** Datos completos de una cuenta, sin contraseña. Solo para su dueño o para un administrador. */
public record UserResponse(
    Integer id,
    String userName,
    String email,
    String profilePictureUrl,
    RoleResponse role,
    @JsonProperty("isActive") Boolean isActive,
    LocalDateTime deactivatedAt,
    LocalDateTime createdAt,
    LocalDateTime updateAt
) {
    public record RoleResponse(Integer id, String name) {}

    public static UserResponse from(User user) {
        return new UserResponse(
                user.getId(),
                user.getUserName(),
                user.getEmail(),
                user.getProfilePictureUrl(),
                new RoleResponse(user.getRole().getId(), user.getRole().getName()),
                user.getIsActive(),
                user.getDeactivatedAt(),
                user.getCreatedAt(),
                user.getUpdateAt());
    }
}
