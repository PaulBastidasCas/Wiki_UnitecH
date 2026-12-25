package com.wiki.wiki_unitec.models.dtos.content;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Agrega una sección a un artículo existente. Con {@code parentId} queda como subsección. */
public record CreateSectionRequest(
    @NotNull(message = "Indica a qué artículo pertenece la sección")
    Integer articleId,

    Integer parentId,

    @NotBlank(message = "Cada sección necesita un nombre")
    @Size(max = 100, message = "El nombre de una sección no puede superar los 100 caracteres")
    String name,

    @Size(max = 200_000, message = "El texto de una sección es demasiado largo")
    String description,

    @Size(max = 255, message = "La URL de una imagen es demasiado larga")
    String imageUrl
) {}
