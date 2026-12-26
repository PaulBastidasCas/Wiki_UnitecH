package com.wiki.wiki_unitec.models;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.Formula;
import org.hibernate.annotations.Immutable;
import lombok.Getter;
import java.time.LocalDateTime;

@Getter
@Entity
@Immutable 
@Table(name = "vw_active_articles")
public class ActiveArticleView {

    @Id
    private Integer id;

    private String title;

    @Column(columnDefinition = "TEXT")
    private String content;

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    /** Se lee de la tabla y no de la vista: así no hay que modificar la vista que ya existe en producción. */
    @Formula("(select a.cover_image_url from articles a where a.id = id)")
    private String coverImageUrl;

    @Column(name = "section_name")
    private String sectionName;

    @Column(columnDefinition = "json")
    private String authors;
}