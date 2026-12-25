package com.wiki.wiki_unitec.models.dtos.content;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.LocalDateTime;
import java.util.List;

public record ArticleResponse(
    Integer id,
    String title,
    String content,
    List<SectionResponse> sections,
    List<AuthorResponse> authors,
    String coverImageUrl,
    @JsonProperty("isActive") Boolean isActive,
    LocalDateTime deactivatedAt,
    LocalDateTime createdAt,
    LocalDateTime updateAt
) {}
