package com.wiki.wiki_unitec.models.dtos.user;

import jakarta.validation.constraints.NotNull;

public record UpdateRoleRequest(
    @NotNull(message = "El rol es obligatorio") Integer roleId
) {}
