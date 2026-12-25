package com.wiki.wiki_unitec.models.dtos.content;

import java.time.LocalDateTime;
import java.util.List;

public record SectionResponse(
    Integer id,
    String name,
    String description,
    String imageUrl,
    List<SectionResponse> subSections,
    LocalDateTime createdAt
) {}
