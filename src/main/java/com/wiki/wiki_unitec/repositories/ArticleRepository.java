package com.wiki.wiki_unitec.repositories;

import org.springframework.data.jpa.repository.JpaRepository;

import com.wiki.wiki_unitec.models.Article;

public interface ArticleRepository extends JpaRepository<Article, Integer>{

}
