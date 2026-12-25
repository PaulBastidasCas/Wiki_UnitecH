package com.wiki.wiki_unitec.repositories;

import com.wiki.wiki_unitec.models.ArticleRevision;
import com.wiki.wiki_unitec.models.dtos.content.RevisionResponse;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ArticleRevisionRepository extends JpaRepository<ArticleRevision, Integer> {

    @Query("""
            select new com.wiki.wiki_unitec.models.dtos.content.RevisionResponse(r.id, r.title, r.replacedBy, r.createdAt)
            from ArticleRevision r
            where r.articleId = :articleId
            order by r.id desc""")
    List<RevisionResponse> findSummaries(@Param("articleId") Integer articleId);

    Optional<ArticleRevision> findByIdAndArticleId(Integer id, Integer articleId);

    /** Conserva solo las {@code keep} versiones más recientes de un artículo. */
    @Modifying
    @Query(nativeQuery = true, value = """
            delete from article_revisions
            where article_id = :articleId
              and id not in (select id from article_revisions
                             where article_id = :articleId
                             order by id desc limit :keep)""")
    void prune(@Param("articleId") Integer articleId, @Param("keep") int keep);
}
