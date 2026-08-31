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
    private final UserRepository userRepository;

    public ArticleService(ArticleRepository articleRepository, 
                          ActiveArticleViewRepository activeArticleViewRepository,
                          UserRepository userRepository) {
        this.articleRepository = articleRepository;
        this.activeArticleViewRepository = activeArticleViewRepository;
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
        User author = userRepository.findByEmail(authorEmail)
                .orElseThrow(() -> new ResourceNotFoundException("Autor no encontrado"));

        Article article = new Article();
        article.setTitle(request.title());
        article.setContent(request.content());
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
            Font fontItalic = FontFactory.getFont(FontFactory.TIMES_ITALIC, 10);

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

            String sectionName = (article.getSections() != null && !article.getSections().isEmpty()) 
                    ? article.getSections().get(0).getName() 
                    : "Sin sección";

            Paragraph sectionInfo = new Paragraph("Sección principal: " + sectionName, fontNormal);
            sectionInfo.setAlignment(Element.ALIGN_CENTER);
            document.add(sectionInfo);

            Paragraph date = new Paragraph(dateStr, fontNormal);
            date.setAlignment(Element.ALIGN_CENTER);
            document.add(date);

            document.newPage(); 

            Paragraph bodyTitle = new Paragraph(article.getTitle(), fontTitle);
            bodyTitle.setAlignment(Element.ALIGN_CENTER);
            document.add(bodyTitle);
            document.add(new Paragraph("\n"));

            int imageCounter = 1;

            if (article.getContent() != null && !article.getContent().isBlank()) {
                String[] paragraphs = article.getContent().split("\n");
                for (String p : paragraphs) {
                    if (p.trim().isEmpty()) continue;
                    Paragraph para = new Paragraph(p.trim(), fontNormal);
                    para.setFirstLineIndent(36); 
                    para.setSpacingAfter(12);
                    document.add(para);
                }
            }

            if (article.getCoverImageUrl() != null && !article.getCoverImageUrl().isBlank()) {
                try {
                    com.lowagie.text.Image coverPdfImg = com.lowagie.text.Image.getInstance(article.getCoverImageUrl());
                    coverPdfImg.scaleToFit(280, 200);
                    coverPdfImg.setAlignment(Element.ALIGN_CENTER);
                    document.add(coverPdfImg);

                    Paragraph coverCaption = new Paragraph("Imagen " + imageCounter++, fontItalic);
                    coverCaption.setAlignment(Element.ALIGN_CENTER);
                    coverCaption.setSpacingAfter(15);
                    document.add(coverCaption);
                } catch (Exception ignored) {}
            }

            if (article.getSections() != null && !article.getSections().isEmpty()) {
                List<Section> mainSections = article.getSections().stream()
                        .filter(s -> s.getParentSection() == null)
                        .toList();

                for (Section sec : mainSections) {
                    Paragraph secTitle = new Paragraph(sec.getName(), fontTitle);
                    secTitle.setSpacingBefore(12);
                    document.add(secTitle);

                    if (sec.getImageUrl() != null && !sec.getImageUrl().isBlank()) {
                        try {
                            com.lowagie.text.Image pdfImg = com.lowagie.text.Image.getInstance(sec.getImageUrl());
                            pdfImg.scaleToFit(300, 200);
                            pdfImg.setAlignment(Element.ALIGN_CENTER);
                            document.add(pdfImg);

                            Paragraph imgCaption = new Paragraph("Imagen " + imageCounter++, fontItalic);
                            imgCaption.setAlignment(Element.ALIGN_CENTER);
                            imgCaption.setSpacingAfter(10);
                            document.add(imgCaption);
                        } catch (Exception ignored) {}
                    }

                    if (sec.getDescription() != null && !sec.getDescription().isBlank()) {
                        Paragraph secDesc = new Paragraph(sec.getDescription().trim(), fontNormal);
                        secDesc.setFirstLineIndent(36);
                        secDesc.setSpacingAfter(12);
                        document.add(secDesc);
                    }

                    if (sec.getSubSections() != null && !sec.getSubSections().isEmpty()) {
                        for (Section sub : sec.getSubSections()) {
                            Paragraph subTitle = new Paragraph(sub.getName(), fontTitle);
                            subTitle.setSpacingBefore(6);
                            document.add(subTitle);

                            if (sub.getImageUrl() != null && !sub.getImageUrl().isBlank()) {
                                try {
                                    com.lowagie.text.Image pdfSubImg = com.lowagie.text.Image.getInstance(sub.getImageUrl());
                                    pdfSubImg.scaleToFit(300, 200);
                                    pdfSubImg.setAlignment(Element.ALIGN_CENTER);
                                    document.add(pdfSubImg);

                                    Paragraph subImgCaption = new Paragraph("Imagen " + imageCounter++, fontItalic);
                                    subImgCaption.setAlignment(Element.ALIGN_CENTER);
                                    subImgCaption.setSpacingAfter(10);
                                    document.add(subImgCaption);
                                } catch (Exception ignored) {}
                            }

                            if (sub.getDescription() != null && !sub.getDescription().isBlank()) {
                                Paragraph subDesc = new Paragraph(sub.getDescription().trim(), fontNormal);
                                subDesc.setFirstLineIndent(36);
                                subDesc.setSpacingAfter(12);
                                document.add(subDesc);
                            }
                        }
                    }
                }
            }

            document.close();
        } catch (DocumentException e) {
            throw new RuntimeException("Error al generar el PDF", e);
        }

        return out.toByteArray();
    }
}