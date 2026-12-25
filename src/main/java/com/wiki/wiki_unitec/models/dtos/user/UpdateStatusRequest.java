package com.wiki.wiki_unitec.models.dtos.user;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotNull;

public record UpdateStatusRequest(
    @JsonProperty("isActive")
    @NotNull(message = "El estado es obligatorio")
    Boolean isActive
) {}
