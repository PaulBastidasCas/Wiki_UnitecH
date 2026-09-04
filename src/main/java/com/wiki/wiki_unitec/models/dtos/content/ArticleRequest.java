package com.wiki.wiki_unitec.models.dtos.content;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonProperty;

public record ArticleRequest(
    String title,
    String content,
    String coverImageUrl,
    Boolean active,
    @JsonProperty("isActive")
    Boolean isActive,
    List<SectionRequest> sections
) {}