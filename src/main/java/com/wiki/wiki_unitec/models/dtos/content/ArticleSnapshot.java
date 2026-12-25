package com.wiki.wiki_unitec.models.dtos.content;

import java.util.List;

/** Contenido de un artículo guardado en el historial. */
public record ArticleSnapshot(String title, String content, String coverImageUrl, List<SectionRequest> sections) {}
