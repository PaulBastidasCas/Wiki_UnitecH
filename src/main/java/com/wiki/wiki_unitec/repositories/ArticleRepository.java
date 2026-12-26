package com.wiki.wiki_unitec.repositories;

import com.wiki.wiki_unitec.models.Article;
import com.wiki.wiki_unitec.models.dtos.content.ArticleSummary;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ArticleRepository extends JpaRepository<Article, Integer> {

    @Query("""
            select new com.wiki.wiki_unitec.models.dtos.content.ArticleSummary(
                a.id, a.title, a.coverImageUrl, a.isActive, a.updateAt)
            from Article a
            order by a.id desc""")
    List<ArticleSummary> findAllSummaries();

    @Query("""
            select new com.wiki.wiki_unitec.models.dtos.content.ArticleSummary(
                a.id, a.title, a.coverImageUrl, a.isActive, a.updateAt)
            from Article a join a.authors author
            where author.email = :email
            order by a.id desc""")
    List<ArticleSummary> findSummariesByAuthor(@Param("email") String email);
}
