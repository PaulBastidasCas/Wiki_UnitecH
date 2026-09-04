package com.wiki.wiki_unitec.models.dtos.content;

import com.fasterxml.jackson.annotation.JsonProperty;

public record ArticleSummary(
    Integer id,
    String title,
    @JsonProperty("isActive") Boolean isActive
) {}