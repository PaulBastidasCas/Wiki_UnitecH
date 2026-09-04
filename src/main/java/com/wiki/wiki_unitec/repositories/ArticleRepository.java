package com.wiki.wiki_unitec.repositories;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import com.wiki.wiki_unitec.models.Article;
import com.wiki.wiki_unitec.models.dtos.content.ArticleSummary;

public interface ArticleRepository extends JpaRepository<Article, Integer>{

    @EntityGraph(attributePaths = {"sections", "authors"})
    Optional<Article> findById(Integer id);

    @Query("SELECT new com.wiki.wiki_unitec.models.dtos.content.ArticleSummary(a.id, a.title, a.isActive) FROM Article a")
    List<ArticleSummary> findAllAdminSummaries();
}
