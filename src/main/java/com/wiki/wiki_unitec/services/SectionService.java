package com.wiki.wiki_unitec.services;

import com.wiki.wiki_unitec.exceptions.BadRequestException;
import com.wiki.wiki_unitec.models.Article;
import com.wiki.wiki_unitec.models.Section;
import com.wiki.wiki_unitec.models.dtos.content.CreateSectionRequest;
import com.wiki.wiki_unitec.models.dtos.content.SectionResponse;
import com.wiki.wiki_unitec.repositories.SectionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class SectionService {

    private final SectionRepository sectionRepository;
    private final ArticleService articleService;
    private final ImageUrlPolicy imageUrlPolicy;

    public SectionService(SectionRepository sectionRepository, ArticleService articleService,
                          ImageUrlPolicy imageUrlPolicy) {
        this.sectionRepository = sectionRepository;
        this.articleService = articleService;
        this.imageUrlPolicy = imageUrlPolicy;
    }

    public List<SectionResponse> getAllSections() {
        return ArticleMapper.toTree(sectionRepository.findAllOfActiveArticles());
    }

    @Transactional
    public SectionResponse createSection(CreateSectionRequest request, Actor actor) {
        imageUrlPolicy.check(request.imageUrl());
        Article article = articleService.findManageable(request.articleId(), actor);

        Section section = new Section();
        section.setName(request.name());
        section.setDescription(request.description());
        section.setImageUrl(request.imageUrl());
        section.setArticle(article);
        if (request.parentId() != null) {
            section.setParentSection(findParent(article, request.parentId()));
        }
        return ArticleMapper.toResponse(sectionRepository.save(section));
    }

    private static Section findParent(Article article, Integer parentId) {
        Section parent = article.getSections().stream()
                .filter(s -> s.getId().equals(parentId))
                .findFirst()
                .orElseThrow(() -> new BadRequestException("La sección principal no pertenece a ese artículo"));

        int depth = 1;
        for (Section s = parent; s != null; s = s.getParentSection()) {
            depth++;
        }
        if (depth > ArticleMapper.MAX_DEPTH) {
            throw new BadRequestException("Las secciones no pueden tener más de " + ArticleMapper.MAX_DEPTH + " niveles");
        }
        return parent;
    }
}
