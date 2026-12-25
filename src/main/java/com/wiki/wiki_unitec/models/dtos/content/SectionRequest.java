package com.wiki.wiki_unitec.models.dtos.content;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

public record SectionRequest(
    @NotBlank(message = "Cada sección necesita un nombre")
    @Size(max = 100, message = "El nombre de una sección no puede superar los 100 caracteres")
    String name,

    @Size(max = 200_000, message = "El texto de una sección es demasiado largo")
    String description,

    @Size(max = 255, message = "La URL de una imagen es demasiado larga")
    String imageUrl,

    List<@Valid @NotNull(message = "Hay una subsección vacía") SectionRequest> subSections
) {}
