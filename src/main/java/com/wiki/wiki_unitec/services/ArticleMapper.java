package com.wiki.wiki_unitec.services;

import com.wiki.wiki_unitec.exceptions.BadRequestException;
import com.wiki.wiki_unitec.models.Article;
import com.wiki.wiki_unitec.models.Section;
import com.wiki.wiki_unitec.models.dtos.content.ArticleResponse;
import com.wiki.wiki_unitec.models.dtos.content.ArticleSnapshot;
import com.wiki.wiki_unitec.models.dtos.content.AuthorResponse;
import com.wiki.wiki_unitec.models.dtos.content.SectionRequest;
import com.wiki.wiki_unitec.models.dtos.content.SectionResponse;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Convierte entre el árbol de secciones que usa la API y la lista plana que devuelve la base, donde
 * {@code Article.sections} mezcla secciones principales y subsecciones.
 */
final class ArticleMapper {

    static final int MAX_DEPTH = 5;
    static final int MAX_SECTIONS = 300;

    private ArticleMapper() {}

    static ArticleResponse toResponse(Article article) {
        Map<Integer, List<Section>> byParent = groupByParent(article.getSections());
        return new ArticleResponse(
                article.getId(),
                article.getTitle(),
                article.getContent(),
                toResponses(byParent, null),
                article.getAuthors().stream()
                        .map(AuthorResponse::from)
                        .sorted(Comparator.comparing(AuthorResponse::id))
                        .toList(),
                article.getCoverImageUrl(),
                article.getIsActive(),
                article.getDeactivatedAt(),
                article.getCreatedAt(),
                article.getUpdateAt());
    }

    /** Arma el árbol de una lista plana de secciones; las que no tienen padre quedan arriba. */
    static List<SectionResponse> toTree(List<Section> sections) {
        return toResponses(groupByParent(sections), null);
    }

    static SectionResponse toResponse(Section section) {
        return toResponse(section, List.of());
    }

    static ArticleSnapshot toSnapshot(Article article) {
        return new ArticleSnapshot(article.getTitle(), article.getContent(), article.getCoverImageUrl(),
                toRequests(groupByParent(article.getSections()), null));
    }

    /** Reemplaza todas las secciones del artículo por las recibidas. */
    static void replaceSections(Article article, List<SectionRequest> requests) {
        article.getSections().clear();
        int[] total = {0};
        article.getSections().addAll(build(requests, article, null, 1, total));
    }

    private static List<Section> build(List<SectionRequest> requests, Article article, Section parent,
                                       int depth, int[] total) {
        List<Section> result = new ArrayList<>();
        if (requests == null || requests.isEmpty()) {
            return result;
        }
        if (depth > MAX_DEPTH) {
            throw new BadRequestException("Las secciones no pueden tener más de " + MAX_DEPTH + " niveles");
        }
        for (SectionRequest request : requests) {
            if (++total[0] > MAX_SECTIONS) {
                throw new BadRequestException("Un artículo no puede tener más de " + MAX_SECTIONS + " secciones");
            }
            Section section = new Section();
            section.setName(request.name());
            section.setDescription(request.description());
            section.setImageUrl(request.imageUrl());
            section.setArticle(article);
            section.setParentSection(parent);
            section.setSubSections(build(request.subSections(), article, section, depth + 1, total));
            result.add(section);
        }
        return result;
    }

    private static Map<Integer, List<Section>> groupByParent(List<Section> sections) {
        Map<Integer, List<Section>> byParent = new HashMap<>();
        sections.stream()
                .sorted(Comparator.comparing(Section::getId))
                .forEach(s -> byParent.computeIfAbsent(
                        s.getParentSection() == null ? null : s.getParentSection().getId(),
                        k -> new ArrayList<>()).add(s));
        return byParent;
    }

    private static List<SectionResponse> toResponses(Map<Integer, List<Section>> byParent, Integer parentId) {
        return byParent.getOrDefault(parentId, List.of()).stream()
                .map(s -> toResponse(s, toResponses(byParent, s.getId())))
                .toList();
    }

    private static SectionResponse toResponse(Section s, List<SectionResponse> children) {
        return new SectionResponse(s.getId(), s.getName(), s.getDescription(), s.getImageUrl(), children,
                s.getCreatedAt());
    }

    private static List<SectionRequest> toRequests(Map<Integer, List<Section>> byParent, Integer parentId) {
        return byParent.getOrDefault(parentId, List.of()).stream()
                .map(s -> new SectionRequest(s.getName(), s.getDescription(), s.getImageUrl(),
                        toRequests(byParent, s.getId())))
                .toList();
    }
}
