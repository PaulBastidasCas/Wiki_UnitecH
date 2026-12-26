package com.wiki.wiki_unitec.models.dtos.content;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.LocalDateTime;

public record ArticleSummary(
    Integer id,
    String title,
    String coverImageUrl,
    @JsonProperty("isActive") Boolean isActive,
    LocalDateTime updateAt
) {}