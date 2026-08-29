package com.wiki.wiki_unitec.services;

import com.lowagie.text.*;
import com.lowagie.text.pdf.PdfWriter;
import com.wiki.wiki_unitec.exceptions.ResourceNotFoundException;
import com.wiki.wiki_unitec.models.ActiveArticleView;
import com.wiki.wiki_unitec.models.Article;
import com.wiki.wiki_unitec.models.Section;
import com.wiki.wiki_unitec.models.User;
import com.wiki.wiki_unitec.models.dtos.content.ArticleRequest;
import com.wiki.wiki_unitec.repositories.ActiveArticleViewRepository;
import com.wiki.wiki_unitec.repositories.ArticleRepository;
import com.wiki.wiki_unitec.repositories.SectionRepository;
import com.wiki.wiki_unitec.repositories.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.ByteArrayOutputStream;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class ArticleService {

    private final ArticleRepository articleRepository;
    private final ActiveArticleViewRepository activeArticleViewRepository;
    private final SectionRepository sectionRepository;
    private final UserRepository userRepository;

    public ArticleService(ArticleRepository articleRepository, 
                          ActiveArticleViewRepository activeArticleViewRepository,
                          SectionRepository sectionRepository, 
                          UserRepository userRepository) {
        this.articleRepository = articleRepository;
        this.activeArticleViewRepository = activeArticleViewRepository;
        this.sectionRepository = sectionRepository;
        this.userRepository = userRepository;
    }

    public List<ActiveArticleView> getAllActiveArticles() {
        return activeArticleViewRepository.findAll();
    }

    public Article getArticleById(Integer id) {
        return articleRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Artículo no encontrado"));
    }

    @Transactional
    public Article createArticle(ArticleRequest request, String authorEmail) {
        Section section = sectionRepository.findById(request.sectionId())
                .orElseThrow(() -> new ResourceNotFoundException("Sección no encontrada"));
        
        User author = userRepository.findByEmail(authorEmail)
                .orElseThrow(() -> new ResourceNotFoundException("Autor no encontrado"));

        Article article = new Article();
        article.setTitle(request.title());
        article.setContent(request.content());
        article.setSection(section);
        article.setAuthors(Set.of(author));

        return articleRepository.save(article);
    }

    @Transactional
    public void deactivateArticle(Integer id) {
        Article article = getArticleById(id);
        article.setIsActive(false); 
        articleRepository.save(article);
    }

    public byte[] downloadArticleAsApa7Pdf(Integer articleId) {
        Article article = getArticleById(articleId);
        ByteArrayOutputStream out = new ByteArrayOutputStream();

        Document document = new Document(PageSize.LETTER, 72, 72, 72, 72); 
        
        try {
            PdfWriter.getInstance(document, out);
            document.open();

            Font fontTitle = FontFactory.getFont(FontFactory.TIMES_BOLD, 12);
            Font fontNormal = FontFactory.getFont(FontFactory.TIMES_ROMAN, 12);

            @SuppressWarnings("null")
            String authorsStr = article.getAuthors().stream()
                    .map(User::getUserName)
                    .collect(Collectors.joining(", "));
            String dateStr = LocalDate.now().format(DateTimeFormatter.ofPattern("d 'de' MMMM 'de' yyyy"));

            document.add(new Paragraph("\n\n\n")); 
            
            Paragraph title = new Paragraph(article.getTitle(), fontTitle);
            title.setAlignment(Element.ALIGN_CENTER);
            document.add(title);
            
            document.add(new Paragraph("\n")); 

            Paragraph authors = new Paragraph(authorsStr, fontNormal);
            authors.setAlignment(Element.ALIGN_CENTER);
            document.add(authors);

            Paragraph affiliation = new Paragraph("Universidad Técnica del Norte", fontNormal);
            affiliation.setAlignment(Element.ALIGN_CENTER);
            document.add(affiliation);

            Paragraph sectionInfo = new Paragraph("Sección: " + article.getSection().getName(), fontNormal);
            sectionInfo.setAlignment(Element.ALIGN_CENTER);
            document.add(sectionInfo);

            Paragraph date = new Paragraph(dateStr, fontNormal);
            date.setAlignment(Element.ALIGN_CENTER);
            document.add(date);

            document.newPage(); 

            Paragraph bodyTitle = new Paragraph(article.getTitle(), fontTitle);
            bodyTitle.setAlignment(Element.ALIGN_CENTER);
            document.add(bodyTitle);

            String[] paragraphs = article.getContent().split("\n");
            for (String p : paragraphs) {
                if (p.trim().isEmpty()) continue;
                Paragraph para = new Paragraph(p.trim(), fontNormal);
                para.setFirstLineIndent(36); 
                para.setSpacingAfter(12);
                document.add(para);
            }

            document.close();
        } catch (DocumentException e) {
            throw new RuntimeException("Error al generar el PDF", e);
        }

        return out.toByteArray();
    }
}