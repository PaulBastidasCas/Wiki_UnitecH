package com.wiki.wiki_unitec.controllers;

import com.wiki.wiki_unitec.models.ActiveArticleView;
import com.wiki.wiki_unitec.models.Article;
import com.wiki.wiki_unitec.models.dtos.content.ArticleRequest;
import com.wiki.wiki_unitec.models.dtos.content.ArticleSummary;
import com.wiki.wiki_unitec.services.ArticleService;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.util.List;

@RestController
@RequestMapping("/api/articles")
public class ArticleController {

    private final ArticleService articleService;

    public ArticleController(ArticleService articleService) {
        this.articleService = articleService;
    }

    @GetMapping
    public ResponseEntity<List<ActiveArticleView>> getAllArticles() {
        return ResponseEntity.ok(articleService.getAllActiveArticles());
    }

    @GetMapping("/admin/all")
    public ResponseEntity<List<ArticleSummary>> getAllArticlesAdmin() {
        return ResponseEntity.ok(articleService.getAllArticlesAdmin());
    }
    
    @GetMapping("/{id}")
    public ResponseEntity<Article> getArticleById(@PathVariable Integer id) {
        return ResponseEntity.ok(articleService.getArticleById(id));
    }

    @PostMapping
    public ResponseEntity<Article> createArticle(
            @Valid @RequestBody ArticleRequest request, 
            Principal principal 
    ) {
        Article newArticle = articleService.createArticle(request, principal.getName());
        return ResponseEntity.status(HttpStatus.CREATED).body(newArticle);
    }

    @PutMapping("/{id}")
    public ResponseEntity<Article> updateArticle(
            @PathVariable Integer id,
            @Valid @RequestBody ArticleRequest request,
            Principal principal
    ) {
        Article updatedArticle = articleService.updateArticle(id, request, principal.getName());
        return ResponseEntity.ok(updatedArticle);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deactivateArticle(@PathVariable Integer id) {
        articleService.deactivateArticle(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{id}/pdf")
    public ResponseEntity<byte[]> downloadArticlePdf(@PathVariable Integer id) {
        byte[] pdfBytes = articleService.downloadArticleAsApa7Pdf(id);
        
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_PDF);
        headers.setContentDispositionFormData("attachment", "articulo_" + id + ".pdf");
        
        return new ResponseEntity<>(pdfBytes, headers, HttpStatus.OK);
    }
}