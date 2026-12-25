package com.wiki.wiki_unitec.models.dtos.content;

import java.time.LocalDateTime;

public record RevisionResponse(Integer id, String title, String replacedBy, LocalDateTime createdAt) {}
