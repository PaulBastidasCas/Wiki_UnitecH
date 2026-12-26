package com.wiki.wiki_unitec.controllers;

import com.wiki.wiki_unitec.models.ActiveArticleView;
import com.wiki.wiki_unitec.models.dtos.content.ArticleRequest;
import com.wiki.wiki_unitec.models.dtos.content.ArticleResponse;
import com.wiki.wiki_unitec.models.dtos.content.ArticleSummary;
import com.wiki.wiki_unitec.models.dtos.content.RevisionResponse;
import com.wiki.wiki_unitec.security.RateLimiter;
import com.wiki.wiki_unitec.services.Actor;
import com.wiki.wiki_unitec.services.ArticlePdfService;
import com.wiki.wiki_unitec.services.ArticleService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Duration;
import java.util.List;

@RestController
@RequestMapping("/api/articles")
public class ArticleController {

    private final ArticleService articleService;
    private final ArticlePdfService pdfService;
    private final RateLimiter rateLimiter;

    public ArticleController(ArticleService articleService, ArticlePdfService pdfService, RateLimiter rateLimiter) {
        this.articleService = articleService;
        this.pdfService = pdfService;
        this.rateLimiter = rateLimiter;
    }

    /** {@code q} busca en título y contenido. Con {@code page} pagina; el total va en X-Total-Count. */
    @GetMapping
    public ResponseEntity<List<ActiveArticleView>> getAllArticles(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) Integer page,
            @RequestParam(defaultValue = "20") int size) {
        Page<ActiveArticleView> result = articleService.findActive(q, page, size);
        return ResponseEntity.ok()
                .header("X-Total-Count", String.valueOf(result.getTotalElements()))
                .body(result.getContent());
    }

    /** Los artículos que la persona puede editar: todos para un administrador; para los demás, los suyos. */
    @GetMapping("/admin/all")
    public ResponseEntity<List<ArticleSummary>> getManageableArticles(Authentication authentication) {
        return ResponseEntity.ok(articleService.getManageableArticles(Actor.from(authentication)));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ArticleResponse> getArticleById(@PathVariable Integer id, Authentication authentication) {
        return ResponseEntity.ok(articleService.getArticle(id, Actor.from(authentication)));
    }

    @PostMapping
    public ResponseEntity<ArticleResponse> createArticle(@Valid @RequestBody ArticleRequest request,
                                                         Authentication authentication) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(articleService.createArticle(request, Actor.from(authentication)));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ArticleResponse> updateArticle(@PathVariable Integer id,
                                                         @Valid @RequestBody ArticleRequest request,
                                                         Authentication authentication) {
        return ResponseEntity.ok(articleService.updateArticle(id, request, Actor.from(authentication)));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deactivateArticle(@PathVariable Integer id, Authentication authentication) {
        articleService.deactivateArticle(id, Actor.from(authentication));
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{id}/revisions")
    public ResponseEntity<List<RevisionResponse>> getRevisions(@PathVariable Integer id,
                                                               Authentication authentication) {
        return ResponseEntity.ok(articleService.getRevisions(id, Actor.from(authentication)));
    }

    @PostMapping("/{id}/revisions/{revisionId}/restore")
    public ResponseEntity<ArticleResponse> restoreRevision(@PathVariable Integer id,
                                                           @PathVariable Integer revisionId,
                                                           Authentication authentication) {
        return ResponseEntity.ok(articleService.restoreRevision(id, revisionId, Actor.from(authentication)));
    }

    @GetMapping("/{id}/pdf")
    public ResponseEntity<byte[]> downloadArticlePdf(@PathVariable Integer id, Authentication authentication,
                                                     HttpServletRequest http) {
        rateLimiter.check("pdf-ip", http.getRemoteAddr(), 100, Duration.ofMinutes(15));
        byte[] pdf = pdfService.render(articleService.getArticle(id, Actor.from(authentication)));

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_PDF);
        headers.setContentDispositionFormData("attachment", "articulo_" + id + ".pdf");
        return new ResponseEntity<>(pdf, headers, HttpStatus.OK);
    }
}
