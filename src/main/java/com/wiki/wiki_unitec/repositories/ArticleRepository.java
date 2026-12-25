package com.wiki.wiki_unitec.repositories;

import com.wiki.wiki_unitec.models.Article;
import com.wiki.wiki_unitec.models.dtos.content.ArticleSummary;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface ArticleRepository extends JpaRepository<Article, Integer> {

    @Query("""
            select new com.wiki.wiki_unitec.models.dtos.content.ArticleSummary(a.id, a.title, a.isActive)
            from Article a
            order by a.id""")
    List<ArticleSummary> findAllAdminSummaries();
}
