package com.wiki.wiki_unitec.models;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/** Copia del artículo tal como estaba justo antes de una edición. */
@Getter
@NoArgsConstructor
@Entity
@Table(name = "article_revisions")
public class ArticleRevision {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(name = "article_id", nullable = false)
    private Integer articleId;

    @Column(length = 200, nullable = false)
    private String title;

    /** El artículo completo en JSON, con el mismo formato que ArticleRequest. */
    @Column(columnDefinition = "TEXT", nullable = false)
    private String snapshot;

    /** Quién hizo la edición que reemplazó a esta versión. */
    @Column(name = "replaced_by", length = 50, nullable = false)
    private String replacedBy;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    public ArticleRevision(Integer articleId, String title, String snapshot, String replacedBy) {
        this.articleId = articleId;
        this.title = title;
        this.snapshot = snapshot;
        this.replacedBy = replacedBy;
        this.createdAt = LocalDateTime.now();
    }
}
