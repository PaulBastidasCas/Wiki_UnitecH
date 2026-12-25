package com.wiki.wiki_unitec.models.dtos.content;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

public record ArticleRequest(
    @NotBlank(message = "El título es obligatorio")
    @Size(max = 200, message = "El título no puede superar los 200 caracteres")
    String title,

    @NotNull(message = "El contenido es obligatorio")
    @Size(max = 200_000, message = "El contenido es demasiado largo")
    String content,

    @Size(max = 255, message = "La URL de la portada es demasiado larga")
    String coverImageUrl,

    Boolean active,

    @JsonProperty("isActive")
    Boolean isActive,

    List<@Valid @NotNull(message = "Hay una sección vacía") SectionRequest> sections
) {
    /** El frontend envía {@code isActive} o {@code active}; null si no envía ninguno. */
    public Boolean requestedState() {
        return isActive != null ? isActive : active;
    }
}
