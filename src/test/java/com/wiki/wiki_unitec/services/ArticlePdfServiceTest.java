package com.wiki.wiki_unitec.services;

import com.lowagie.text.pdf.PdfReader;
import com.lowagie.text.pdf.parser.PdfTextExtractor;
import com.wiki.wiki_unitec.models.dtos.content.ArticleResponse;
import com.wiki.wiki_unitec.models.dtos.content.AuthorResponse;
import com.wiki.wiki_unitec.models.dtos.content.SectionResponse;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

class ArticlePdfServiceTest {

    private final ImageDownloader noImages = new ImageDownloader(new ImageUrlPolicy("demo")) {
        @Override
        public Optional<byte[]> download(String url) {
            return Optional.empty();
        }
    };

    @Test
    void usesThePublicationDateInSpanish() throws Exception {
        SectionResponse child = new SectionResponse(2, "Detalle", "Texto hijo", null, List.of(), null);
        SectionResponse root = new SectionResponse(1, "Origen", "Texto", null, List.of(child), null);
        LocalDateTime created = LocalDateTime.of(2026, 1, 5, 10, 0);
        ArticleResponse article = new ArticleResponse(1, "Mi título", "Primer párrafo\n\nSegundo", List.of(root),
                List.of(new AuthorResponse(1, "Ana", null)), "https://example.com/x.png", true, null, created, created);

        PdfReader reader = new PdfReader(new ArticlePdfService(noImages, "Ceutec").render(article));
        PdfTextExtractor extractor = new PdfTextExtractor(reader);

        assertThat(reader.getNumberOfPages()).isEqualTo(2);
        assertThat(extractor.getTextFromPage(1)).contains("5 de enero de 2026", "Ana", "Ceutec");
        assertThat(extractor.getTextFromPage(2)).contains("Primer", "Origen", "Detalle", "Texto hijo");
    }
}
