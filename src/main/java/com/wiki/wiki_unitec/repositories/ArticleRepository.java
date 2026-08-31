package com.wiki.wiki_unitec.repositories;

import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import com.wiki.wiki_unitec.models.Article;

public interface ArticleRepository extends JpaRepository<Article, Integer>{

    @EntityGraph(attributePaths = {"sections", "authors"})
    Optional<Article> findById(Integer id);
}
