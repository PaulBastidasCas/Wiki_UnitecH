package com.wiki.wiki_unitec.repositories;

import com.wiki.wiki_unitec.models.ActiveArticleView;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ActiveArticleViewRepository extends JpaRepository<ActiveArticleView, Integer> {

    /** {@code pattern} va en minúsculas y con los comodines escapados con '!'. */
    @Query("""
            select a from ActiveArticleView a
            where lower(a.title) like :pattern escape '!'
               or lower(a.content) like :pattern escape '!'""")
    Page<ActiveArticleView> search(@Param("pattern") String pattern, Pageable pageable);
}
