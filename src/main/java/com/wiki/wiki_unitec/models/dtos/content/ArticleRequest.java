package com.wiki.wiki_unitec.models.dtos.content;

public record ArticleRequest(
    String title,
    String content,
    Integer sectionId 
) {}