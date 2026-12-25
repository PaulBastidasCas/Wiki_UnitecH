package com.wiki.wiki_unitec.services;

import com.lowagie.text.Document;
import com.lowagie.text.DocumentException;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.FontFactory;
import com.lowagie.text.Image;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.pdf.ColumnText;
import com.lowagie.text.pdf.PdfPageEventHelper;
import com.lowagie.text.pdf.PdfWriter;
import com.wiki.wiki_unitec.models.dtos.content.ArticleResponse;
import com.wiki.wiki_unitec.models.dtos.content.AuthorResponse;
import com.wiki.wiki_unitec.models.dtos.content.SectionResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

/** Genera el PDF de un artículo con el formato de un trabajo de estudiante en APA 7. */
@Service
public class ArticlePdfService {

    private static final Logger log = LoggerFactory.getLogger(ArticlePdfService.class);

    private static final float MARGIN = 72;       // 1 pulgada
    private static final float INDENT = 36;       // 0,5 pulgadas
    private static final float LEADING = 24;      // doble espacio para 12 pt
    private static final int MAX_IMAGES = 30;
    private static final DateTimeFormatter DATE =
            DateTimeFormatter.ofPattern("d 'de' MMMM 'de' yyyy", Locale.forLanguageTag("es"));

    private static final Font NORMAL = FontFactory.getFont(FontFactory.TIMES_ROMAN, 12);
    private static final Font BOLD = FontFactory.getFont(FontFactory.TIMES_BOLD, 12);
    private static final Font BOLD_ITALIC = FontFactory.getFont(FontFactory.TIMES_BOLDITALIC, 12);
    private static final Font CAPTION = FontFactory.getFont(FontFactory.TIMES_ITALIC, 10);

    private final ImageDownloader imageDownloader;
    private final String affiliation;

    public ArticlePdfService(ImageDownloader imageDownloader, @Value("${app.pdf.affiliation}") String affiliation) {
        this.imageDownloader = imageDownloader;
        this.affiliation = affiliation;
    }

    public byte[] render(ArticleResponse article) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        Document document = new Document(PageSize.LETTER, MARGIN, MARGIN, MARGIN, MARGIN);
        try {
            PdfWriter.getInstance(document, out).setPageEvent(new PageNumbers());
            document.open();
            addTitlePage(document, article);
            document.newPage();
            addBody(document, article);
            document.close();
        } catch (DocumentException ex) {
            throw new IllegalStateException("Error al generar el PDF", ex);
        }
        return out.toByteArray();
    }

    private void addTitlePage(Document document, ArticleResponse article) {
        String authors = article.authors().stream().map(AuthorResponse::userName).collect(Collectors.joining(", "));
        String mainSection = article.sections().isEmpty() ? "Sin sección" : article.sections().get(0).name();
        LocalDateTime published = article.createdAt() != null ? article.createdAt() : LocalDateTime.now();

        Paragraph title = centered(article.title(), BOLD);
        title.setSpacingAfter(LEADING);
        // OpenPDF ignora setSpacingBefore al inicio de una página: el espacio se hace con líneas vacías.
        for (int i = 0; i < 4; i++) {
            document.add(paragraph(" ", NORMAL));
        }
        document.add(title);
        document.add(centered(authors, NORMAL));
        document.add(centered(affiliation, NORMAL));
        document.add(centered("Sección principal: " + mainSection, NORMAL));
        document.add(centered(published.format(DATE), NORMAL));
    }

    private void addBody(Document document, ArticleResponse article) {
        int[] images = {0};
        document.add(centered(article.title(), BOLD));
        addText(document, article.content());
        addImage(document, article.coverImageUrl(), images);
        addSections(document, article.sections(), 1, images);
    }

    private void addSections(Document document, List<SectionResponse> sections, int level, int[] images) {
        for (SectionResponse section : sections) {
            Paragraph heading = level == 1
                    ? centered(section.name(), BOLD)
                    : paragraph(section.name(), level == 2 ? BOLD : BOLD_ITALIC);
            document.add(heading);
            addImage(document, section.imageUrl(), images);
            addText(document, section.description());
            addSections(document, section.subSections(), level + 1, images);
        }
    }

    private static void addText(Document document, String text) {
        if (text == null) {
            return;
        }
        text.lines().map(String::strip).filter(line -> !line.isEmpty()).forEach(line -> {
            Paragraph paragraph = paragraph(line, NORMAL);
            paragraph.setFirstLineIndent(INDENT);
            document.add(paragraph);
        });
    }

    /** Una imagen que falla se omite: no debe impedir descargar el artículo. */
    private void addImage(Document document, String url, int[] images) {
        if (url == null || url.isBlank() || images[0] >= MAX_IMAGES) {
            return;
        }
        imageDownloader.download(url).ifPresent(bytes -> {
            try {
                Image image = Image.getInstance(bytes);
                image.scaleToFit(300, 200);
                image.setAlignment(Element.ALIGN_CENTER);
                document.add(image);
                Paragraph caption = centered("Imagen " + ++images[0], CAPTION);
                caption.setSpacingAfter(12);
                document.add(caption);
            } catch (IOException | RuntimeException ex) {
                log.warn("Imagen omitida en el PDF: formato no compatible ({})", ex.toString());
            }
        });
    }

    private static Paragraph paragraph(String text, Font font) {
        return new Paragraph(LEADING, text, font);
    }

    private static Paragraph centered(String text, Font font) {
        Paragraph paragraph = paragraph(text, font);
        paragraph.setAlignment(Element.ALIGN_CENTER);
        return paragraph;
    }

    private static class PageNumbers extends PdfPageEventHelper {
        @Override
        public void onEndPage(PdfWriter writer, Document document) {
            ColumnText.showTextAligned(writer.getDirectContent(), Element.ALIGN_RIGHT,
                    new Phrase(String.valueOf(writer.getPageNumber()), NORMAL),
                    document.right(), document.top() + INDENT, 0);
        }
    }
}
