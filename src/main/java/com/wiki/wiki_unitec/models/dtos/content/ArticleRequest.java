package com.wiki.wiki_unitec.models.dtos.content;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record ArticleRequest(
    @NotBlank(message = "El título es obligatorio")
    String title, 
    
    @NotBlank(message = "El contenido es obligatorio")
    String content, 
    
    @NotNull(message = "La sección es obligatoria")
    Integer sectionId
) {}
