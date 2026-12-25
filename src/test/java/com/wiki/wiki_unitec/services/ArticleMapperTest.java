package com.wiki.wiki_unitec.services;

import com.wiki.wiki_unitec.exceptions.BadRequestException;
import com.wiki.wiki_unitec.models.Article;
import com.wiki.wiki_unitec.models.Section;
import com.wiki.wiki_unitec.models.dtos.content.SectionRequest;
import com.wiki.wiki_unitec.models.dtos.content.SectionResponse;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ArticleMapperTest {

    /** Simula lo que devuelve la base: todas las secciones del artículo en una sola lista. */
    private static Article asLoadedFromDatabase(List<SectionRequest> requests) {
        Article article = new Article();
        ArticleMapper.replaceSections(article, requests);
        List<Section> flat = new ArrayList<>();
        flatten(article.getSections(), flat);
        for (int i = 0; i < flat.size(); i++) {
            flat.get(i).setId(i + 1);
        }
        article.setSections(flat);
        return article;
    }

    private static void flatten(List<Section> sections, List<Section> flat) {
        for (Section s : sections) {
            flat.add(s);
            flatten(s.getSubSections(), flat);
        }
    }

    private static SectionRequest section(String name, SectionRequest... children) {
        return new SectionRequest(name, "texto de " + name, null, List.of(children));
    }

    @Test
    void subsectionsAppearOnlyUnderTheirParent() {
        Article article = asLoadedFromDatabase(List.of(section("A", section("A1"), section("A2")), section("B")));

        List<SectionResponse> tree = ArticleMapper.toResponse(article).sections();

        assertThat(tree).extracting(SectionResponse::name).containsExactly("A", "B");
        assertThat(tree.get(0).subSections()).extracting(SectionResponse::name).containsExactly("A1", "A2");
    }

    @Test
    void editingWithoutChangesKeepsTheSameSections() {
        List<SectionRequest> original = List.of(section("A", section("A1", section("A1a"))), section("B"));

        List<SectionRequest> first = ArticleMapper.toSnapshot(asLoadedFromDatabase(original)).sections();
        List<SectionRequest> second = ArticleMapper.toSnapshot(asLoadedFromDatabase(first)).sections();

        assertThat(first).isEqualTo(original);
        assertThat(second).isEqualTo(original);
    }

    @Test
    void rejectsTooManyLevels() {
        SectionRequest nested = section("6");
        for (int level = 5; level >= 1; level--) {
            nested = section(String.valueOf(level), nested);
        }
        List<SectionRequest> sections = List.of(nested);
        assertThatThrownBy(() -> ArticleMapper.replaceSections(new Article(), sections))
                .isInstanceOf(BadRequestException.class);
    }
}
