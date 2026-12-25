package com.wiki.wiki_unitec.repositories;

import com.wiki.wiki_unitec.models.Section;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface SectionRepository extends JpaRepository<Section, Integer> {

    @Query("select s from Section s where s.article.isActive = true order by s.id")
    List<Section> findAllOfActiveArticles();
}
