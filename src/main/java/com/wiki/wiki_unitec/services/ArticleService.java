package com.wiki.wiki_unitec.services;

import com.wiki.wiki_unitec.exceptions.BadRequestException;
import com.wiki.wiki_unitec.exceptions.ResourceNotFoundException;
import com.wiki.wiki_unitec.models.ActiveArticleView;
import com.wiki.wiki_unitec.models.Article;
import com.wiki.wiki_unitec.models.ArticleRevision;
import com.wiki.wiki_unitec.models.User;
import com.wiki.wiki_unitec.models.dtos.content.ArticleRequest;
import com.wiki.wiki_unitec.models.dtos.content.ArticleResponse;
import com.wiki.wiki_unitec.models.dtos.content.ArticleSnapshot;
import com.wiki.wiki_unitec.models.dtos.content.ArticleSummary;
import com.wiki.wiki_unitec.models.dtos.content.RevisionResponse;
import com.wiki.wiki_unitec.models.dtos.content.SectionRequest;
import com.wiki.wiki_unitec.repositories.ActiveArticleViewRepository;
import com.wiki.wiki_unitec.repositories.ArticleRepository;
import com.wiki.wiki_unitec.repositories.ArticleRevisionRepository;
import com.wiki.wiki_unitec.repositories.UserRepository;
import jakarta.persistence.EntityManager;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;
import java.util.Locale;

@Service
@Transactional(readOnly = true)
public class ArticleService {

    private static final int MAX_PAGE_SIZE = 100;
    private static final int KEPT_REVISIONS = 50;

    private final ArticleRepository articleRepository;
    private final ActiveArticleViewRepository activeArticleViewRepository;
    private final ArticleRevisionRepository revisionRepository;
    private final UserRepository userRepository;
    private final ImageUrlPolicy imageUrlPolicy;
    private final EntityManager entityManager;
    private final JsonMapper jsonMapper;

    public ArticleService(ArticleRepository articleRepository,
                          ActiveArticleViewRepository activeArticleViewRepository,
                          ArticleRevisionRepository revisionRepository,
                          UserRepository userRepository,
                          ImageUrlPolicy imageUrlPolicy,
                          EntityManager entityManager,
                          JsonMapper jsonMapper) {
        this.articleRepository = articleRepository;
        this.activeArticleViewRepository = activeArticleViewRepository;
        this.revisionRepository = revisionRepository;
        this.userRepository = userRepository;
        this.imageUrlPolicy = imageUrlPolicy;
        this.entityManager = entityManager;
        this.jsonMapper = jsonMapper;
    }

    /** Artículos activos, del más nuevo al más antiguo. Sin {@code page} los devuelve todos. */
    public Page<ActiveArticleView> findActive(String query, Integer page, int size) {
        Sort newestFirst = Sort.by(Sort.Direction.DESC, "id");
        Pageable pageable = page == null
                ? Pageable.unpaged(newestFirst)
                : PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), MAX_PAGE_SIZE), newestFirst);

        return query == null || query.isBlank()
                ? activeArticleViewRepository.findAll(pageable)
                : activeArticleViewRepository.search(likePattern(query), pageable);
    }

    static String likePattern(String query) {
        String escaped = query.strip().toLowerCase(Locale.ROOT)
                .replace("!", "!!").replace("%", "!%").replace("_", "!_");
        return "%" + escaped + "%";
    }

    /** Activos e inactivos, con el mismo criterio que {@link #canManage}. */
    public List<ArticleSummary> getManageableArticles(Actor actor) {
        return actor.admin()
                ? articleRepository.findAllSummaries()
                : articleRepository.findSummariesByAuthor(actor.email());
    }

    /** Un artículo desactivado solo existe para sus autores y para los administradores. */
    public ArticleResponse getArticle(Integer id, Actor actor) {
        Article article = find(id);
        if (!Boolean.TRUE.equals(article.getIsActive()) && !canManage(article, actor)) {
            throw notFound();
        }
        return ArticleMapper.toResponse(article);
    }

    @Transactional
    public ArticleResponse createArticle(ArticleRequest request, Actor actor) {
        checkImages(request);
        User author = userRepository.findByEmail(actor.email())
                .orElseThrow(() -> new ResourceNotFoundException("Autor no encontrado"));

        Article article = new Article();
        article.getAuthors().add(author);
        article.setIsActive(!Boolean.FALSE.equals(request.requestedState()));
        apply(article, request.title(), request.content(), request.coverImageUrl(), request.sections());
        articleRepository.save(article);

        return reload(article.getId());
    }

    @Transactional
    public ArticleResponse updateArticle(Integer id, ArticleRequest request, Actor actor) {
        checkImages(request);
        Article article = findManageable(id, actor);
        saveRevision(article, actor);

        if (request.requestedState() != null) {
            article.setIsActive(request.requestedState());
        }
        apply(article, request.title(), request.content(), request.coverImageUrl(), request.sections());

        return reload(id);
    }

    @Transactional
    public void deactivateArticle(Integer id, Actor actor) {
        findManageable(id, actor).setIsActive(false);
    }

    public List<RevisionResponse> getRevisions(Integer id, Actor actor) {
        findManageable(id, actor);
        return revisionRepository.findSummaries(id);
    }

    /** Vuelve a una versión anterior. La actual pasa al historial, así que también se puede deshacer. */
    @Transactional
    public ArticleResponse restoreRevision(Integer id, Integer revisionId, Actor actor) {
        Article article = findManageable(id, actor);
        ArticleRevision revision = revisionRepository.findByIdAndArticleId(revisionId, id)
                .orElseThrow(() -> new ResourceNotFoundException("Versión no encontrada"));
        ArticleSnapshot snapshot = jsonMapper.readValue(revision.getSnapshot(), ArticleSnapshot.class);

        saveRevision(article, actor);
        apply(article, snapshot.title(), snapshot.content(), snapshot.coverImageUrl(), snapshot.sections());

        return reload(id);
    }

    /** Para otros servicios que modifican un artículo. */
    Article findManageable(Integer id, Actor actor) {
        Article article = find(id);
        if (!canManage(article, actor)) {
            // Un artículo oculto no debe delatar que existe.
            if (!Boolean.TRUE.equals(article.getIsActive())) {
                throw notFound();
            }
            throw new AccessDeniedException("Solo sus autores o un administrador pueden modificar el artículo");
        }
        return article;
    }

    private Article find(Integer id) {
        return articleRepository.findById(id).orElseThrow(ArticleService::notFound);
    }

    private static ResourceNotFoundException notFound() {
        return new ResourceNotFoundException("Artículo no encontrado");
    }

    private static boolean canManage(Article article, Actor actor) {
        return actor.admin() || (actor.email() != null
                && article.getAuthors().stream().anyMatch(a -> a.getEmail().equals(actor.email())));
    }

    private void saveRevision(Article article, Actor actor) {
        String editor = userRepository.findByEmail(actor.email()).map(User::getUserName).orElse("desconocido");
        String snapshot = jsonMapper.writeValueAsString(ArticleMapper.toSnapshot(article));
        revisionRepository.saveAndFlush(new ArticleRevision(article.getId(), article.getTitle(), snapshot, editor));
        revisionRepository.prune(article.getId(), KEPT_REVISIONS);
    }

    private static void apply(Article article, String title, String content, String coverImageUrl,
                              List<SectionRequest> sections) {
        article.setTitle(title);
        article.setContent(content);
        article.setCoverImageUrl(coverImageUrl);
        ArticleMapper.replaceSections(article, sections);
    }

    /** Las fechas las pone la base: se vuelve a leer para devolver el artículo tal como quedó. */
    private ArticleResponse reload(Integer id) {
        entityManager.flush();
        entityManager.clear();
        return ArticleMapper.toResponse(find(id));
    }

    private void checkImages(ArticleRequest request) {
        imageUrlPolicy.check(request.coverImageUrl());
        checkImages(request.sections(), 1);
    }

    private void checkImages(List<SectionRequest> sections, int depth) {
        if (sections == null) {
            return;
        }
        if (depth > ArticleMapper.MAX_DEPTH) {
            throw new BadRequestException("Las secciones no pueden tener más de " + ArticleMapper.MAX_DEPTH + " niveles");
        }
        for (SectionRequest section : sections) {
            imageUrlPolicy.check(section.imageUrl());
            checkImages(section.subSections(), depth + 1);
        }
    }
}
