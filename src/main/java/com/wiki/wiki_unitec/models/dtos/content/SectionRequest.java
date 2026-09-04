package com.wiki.wiki_unitec.models.dtos.content;

import java.util.List;

public record SectionRequest(
    String name,
    String description,
    String imageUrl,
    List<SectionRequest> subSections
) {}
