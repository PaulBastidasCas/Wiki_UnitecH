package com.wiki.wiki_unitec;

import com.jayway.jsonpath.JsonPath;
import com.wiki.wiki_unitec.repositories.UserRepository;
import com.wiki.wiki_unitec.repositories.RolRepository;
import com.wiki.wiki_unitec.repositories.VerificationCodeRepository;
import com.wiki.wiki_unitec.services.AuthEvents;
import com.wiki.wiki_unitec.services.EmailService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.event.ApplicationEvents;
import org.springframework.test.context.event.RecordApplicationEvents;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Recorre la aplicación completa sobre PostgreSQL: migraciones, entidades, consultas y reglas de negocio. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@RecordApplicationEvents
@EnabledIfEnvironmentVariable(named = "TEST_DB_URL", matches = ".+")
class WikiFlowIntegrationTest {

    private static final String PASSWORD = "clave-segura-1";

    @Autowired MockMvc mvc;
    @Autowired ApplicationEvents events;
    @Autowired UserRepository users;
    @Autowired RolRepository roles;
    @Autowired VerificationCodeRepository codes;
    @MockitoBean EmailService emailService;

    private String id;

    @BeforeEach
    void setUp() {
        id = UUID.randomUUID().toString().substring(0, 8);
    }

    private ResultActions call(HttpMethod method, String path, String token, String json) throws Exception {
        MockHttpServletRequestBuilder request = request(method, path).contentType(MediaType.APPLICATION_JSON);
        if (token != null) {
            request.header("Authorization", "Bearer " + token);
        }
        return mvc.perform(json == null ? request : request.content(json));
    }

    private ResultActions post(String path, String token, String json) throws Exception {
        return call(HttpMethod.POST, path, token, json);
    }

    private static String read(ResultActions result, String path) throws Exception {
        return String.valueOf((Object) JsonPath.read(result.andReturn().getResponse().getContentAsString(), path));
    }

    private void register(String name) throws Exception {
        post("/api/auth/register", null, """
                {"username": "%s", "email": "%s@Example.com", "password": "%s"}""".formatted(name, name, PASSWORD))
                .andExpect(status().isOk());
    }

    private String verificationCode(String name) {
        return codes.findAll().stream().filter(c -> c.getEmail().equals(name + "@example.com") && !c.getUsed())
                .findFirst().orElseThrow().getCode();
    }

    private ResultActions verify(String name, String code) throws Exception {
        return post("/api/auth/verify", null, """
                {"email": "%s@example.com", "code": "%s"}""".formatted(name, code));
    }

    private ResultActions login(String name, String password) throws Exception {
        return post("/api/auth/login", null, """
                {"email": "%s@example.com", "password": "%s"}""".formatted(name, password));
    }

    private String newAccount(String prefix) throws Exception {
        String name = prefix + id;
        register(name);
        verify(name, verificationCode(name)).andExpect(status().isOk());
        return read(login(name, PASSWORD).andExpect(status().isOk()), "$.token");
    }

    @Test
    void articleLifecycle() throws Exception {
        String author = newAccount("autor");
        String other = newAccount("otro");
        String v1 = """
                {"title": "Historia %s", "content": "100%% real", "sections": [
                  {"name": "A", "subSections": [{"name": "A1", "subSections": [{"name": "A1a"}]}]}, {"name": "B"}]}"""
                .formatted(id);

        ResultActions created = post("/api/articles", author, v1).andExpect(status().isCreated())
                .andExpect(jsonPath("$.createdAt").isNotEmpty());
        String url = "/api/articles/" + read(created, "$.id");

        // Guardar varias veces lo mismo no duplica secciones.
        for (int i = 0; i < 2; i++) {
            call(HttpMethod.PUT, url, author, v1).andExpect(status().isOk());
        }
        call(HttpMethod.GET, url, null, null).andExpect(status().isOk())
                .andExpect(jsonPath("$.sections.length()").value(2))
                .andExpect(jsonPath("$.sections[0].subSections[0].subSections[0].name").value("A1a"))
                .andExpect(jsonPath("$.authors[0].userName").value("autor" + id))
                .andExpect(content().string(not(containsString("@example.com"))))
                .andExpect(content().string(not(containsString("password"))));

        call(HttpMethod.GET, "/api/articles?q=historia " + id + "&page=0&size=5", null, null)
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1));
        call(HttpMethod.GET, "/api/articles", null, null).andExpect(status().isOk());

        // Solo el autor puede modificarlo.
        String v2 = "{\"title\": \"Otra\", \"content\": \"Nuevo\"}";
        call(HttpMethod.PUT, url, other, v2).andExpect(status().isForbidden());
        call(HttpMethod.DELETE, url, other, null).andExpect(status().isForbidden());
        call(HttpMethod.PUT, url, author, v2).andExpect(status().isOk())
                .andExpect(jsonPath("$.sections.length()").value(0));

        // Restaurar la versión anterior.
        ResultActions revisions = call(HttpMethod.GET, url + "/revisions", author, null)
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(3));
        post(url + "/revisions/" + read(revisions, "$[0].id") + "/restore", author, null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Historia " + id))
                .andExpect(jsonPath("$.sections.length()").value(2));

        call(HttpMethod.GET, url + "/pdf", null, null).andExpect(status().isOk());

        // Desactivado: desaparece para todos menos para su autor.
        call(HttpMethod.DELETE, url, author, null).andExpect(status().isNoContent());
        call(HttpMethod.GET, url, null, null).andExpect(status().isNotFound());
        call(HttpMethod.GET, url, other, null).andExpect(status().isNotFound());
        call(HttpMethod.GET, url + "/pdf", null, null).andExpect(status().isNotFound());
        call(HttpMethod.GET, url, author, null).andExpect(status().isOk());
    }

    /** Un editor necesita su lista para abrir sus artículos, pero no debe ver los borradores ajenos. */
    @Test
    void editorsListTheirOwnArticlesAndAdministratorsAllOfThem() throws Exception {
        String cover = "https://res.cloudinary.com/demo/image/upload/v1/portada.png";
        String article = """
                {"title": "%s", "content": "C", "coverImageUrl": "%s", "isActive": %s}""";
        newAccount("editor");
        setRole("editor", "EDITOR");
        String editor = read(login("editor" + id, PASSWORD), "$.token");
        String other = newAccount("colega");
        newAccount("jefa");
        setRole("jefa", "ADMIN");
        String admin = read(login("jefa" + id, PASSWORD), "$.token");

        post("/api/articles", editor, article.formatted("Mio " + id, cover, true)).andExpect(status().isCreated());
        post("/api/articles", editor, article.formatted("Borrador " + id, cover, false)).andExpect(status().isCreated());
        post("/api/articles", other, article.formatted("Ajeno " + id, cover, false)).andExpect(status().isCreated());

        call(HttpMethod.GET, "/api/articles/admin/all", editor, null).andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].title").value("Borrador " + id))
                .andExpect(jsonPath("$[0].isActive").value(false))
                .andExpect(jsonPath("$[0].updateAt").isNotEmpty());
        call(HttpMethod.GET, "/api/articles/admin/all", admin, null).andExpect(status().isOk())
                .andExpect(content().string(containsString("Mio " + id)))
                .andExpect(content().string(containsString("Ajeno " + id)));

        mvc.perform(request(HttpMethod.GET, "/api/articles").param("q", "mio " + id).param("page", "0"))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].coverImageUrl").value(cover));
        call(HttpMethod.GET, "/api/users/roles", admin, null).andExpect(status().isOk())
                .andExpect(content().string(containsString("EDITOR")));
    }

    /** La vista de producción unía las secciones: un artículo con nueve salía nueve veces. */
    @Test
    void anArticleIsListedOnceNoMatterHowManySectionsItHas() throws Exception {
        String author = newAccount("autora");
        post("/api/articles", author, """
                {"title": "Unico %s", "content": "C", "isActive": true, "sections": [
                  {"name": "Uno", "subSections": [{"name": "Uno A"}, {"name": "Uno B"}]},
                  {"name": "Dos"}, {"name": "Tres"}]}""".formatted(id)).andExpect(status().isCreated());
        post("/api/articles", author, """
                {"title": "Unico oculto %s", "content": "C", "isActive": false}""".formatted(id))
                .andExpect(status().isCreated());

        mvc.perform(request(HttpMethod.GET, "/api/articles").param("q", "unico").param("page", "0"))
                .andExpect(status().isOk())
                .andExpect(header().string("X-Total-Count", "1"))
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].sectionName").value("Uno"));
    }

    /** Un disparador de producción guardaba todo como inactivo: nadie nuevo podía entrar ni publicar. */
    @Test
    void newAccountsCanLogInAndNewArticlesKeepTheRequestedState() throws Exception {
        String author = newAccount("nueva");
        String article = """
                {"title": "%s", "content": "C", "isActive": %s}""";
        post("/api/articles", author, article.formatted("Visible", true))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.isActive").value(true));
        post("/api/articles", author, article.formatted("Oculto", false))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.isActive").value(false));
    }

    private void setRole(String prefix, String role) {
        var user = users.findByEmail(prefix + id + "@example.com").orElseThrow();
        user.setRole(roles.findByName(role).orElseThrow());
        users.save(user);
    }

    @Test
    void aVerificationCodeStopsWorkingAfterFiveFailures() throws Exception {
        String name = "codigo" + id;
        register(name);
        String code = verificationCode(name);
        String wrong = code.equals("000000") ? "111111" : "000000";

        login(name, PASSWORD).andExpect(status().isBadRequest());
        for (int i = 0; i < 5; i++) {
            verify(name, wrong).andExpect(status().isBadRequest());
        }
        verify(name, code).andExpect(status().isBadRequest());

        post("/api/auth/resend-verification", null, "{\"email\": \"%s@example.com\"}".formatted(name))
                .andExpect(status().isOk());
        verify(name, verificationCode(name)).andExpect(status().isOk());
        login(name, PASSWORD).andExpect(status().isOk());
    }

    @Test
    void passwordResetClosesSessionsAndTheLinkWorksOnce() throws Exception {
        String token = newAccount("clave");
        String email = "clave" + id + "@example.com";

        post("/api/emails/recover-password", null, "{\"email\": \"nadie-%s@example.com\"}".formatted(id))
                .andExpect(status().isOk());
        assertThat(events.stream(AuthEvents.PasswordResetRequested.class)).isEmpty();

        post("/api/emails/recover-password", null, "{\"email\": \"%s\"}".formatted(email)).andExpect(status().isOk());
        String link = events.stream(AuthEvents.PasswordResetRequested.class).findFirst().orElseThrow().token();
        String body = "{\"token\": \"%s\", \"newPassword\": \"otra-clave-2\"}".formatted(link);

        post("/api/auth/reset-password", null, body).andExpect(status().isOk());
        post("/api/auth/reset-password", null, body).andExpect(status().isBadRequest());
        call(HttpMethod.GET, "/api/users/me", token, null).andExpect(status().isUnauthorized());
        login("clave" + id, PASSWORD).andExpect(status().isUnauthorized());
        login("clave" + id, "otra-clave-2").andExpect(status().isOk());
    }

    @Test
    void administratorsManageAccountsButNotTheirOwnRole() throws Exception {
        newAccount("jefe");
        String member = newAccount("miembro");
        var admin = users.findByEmail("jefe" + id + "@example.com").orElseThrow();
        admin.setRole(roles.findByName("ADMIN").orElseThrow());
        users.save(admin);
        String adminToken = read(login("jefe" + id, PASSWORD), "$.token");
        Integer memberId = users.findByEmail("miembro" + id + "@example.com").orElseThrow().getId();

        call(HttpMethod.PUT, "/api/users/" + admin.getId() + "/status", adminToken, "{\"isActive\": false}")
                .andExpect(status().isBadRequest());
        call(HttpMethod.PUT, "/api/users/" + memberId + "/status", adminToken, "{\"isActive\": false}")
                .andExpect(status().isOk()).andExpect(jsonPath("$.isActive").value(false));

        call(HttpMethod.GET, "/api/users/me", member, null).andExpect(status().isUnauthorized());
        login("miembro" + id, PASSWORD).andExpect(status().isForbidden());
        call(HttpMethod.GET, "/api/users/all", adminToken, null).andExpect(status().isOk())
                .andExpect(content().string(not(containsString("$2a$"))));
    }

    @Test
    void sectionsAreAddedToAnArticleAndSearchTreatsWildcardsAsText() throws Exception {
        String author = newAccount("secciones");
        String other = newAccount("ajeno");
        String articleId = read(post("/api/articles", author,
                "{\"title\": \"50%% de %s\", \"content\": \"C\"}".formatted(id)).andExpect(status().isCreated()), "$.id");
        String root = "{\"articleId\": %s, \"name\": \"Raíz\"}".formatted(articleId);

        post("/api/sections", other, root).andExpect(status().isForbidden());
        post("/api/sections", author, "{\"name\": \"Suelta\"}").andExpect(status().isBadRequest());
        String rootId = read(post("/api/sections", author, root).andExpect(status().isCreated()), "$.id");
        post("/api/sections", author, "{\"articleId\": %s, \"parentId\": %s, \"name\": \"Hija\"}"
                .formatted(articleId, rootId)).andExpect(status().isCreated());

        call(HttpMethod.GET, "/api/articles/" + articleId, null, null)
                .andExpect(jsonPath("$.sections.length()").value(1))
                .andExpect(jsonPath("$.sections[0].subSections[0].name").value("Hija"));
        call(HttpMethod.GET, "/api/sections", author, null).andExpect(status().isOk());

        mvc.perform(request(HttpMethod.GET, "/api/articles").param("q", "50% DE " + id))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1));
        mvc.perform(request(HttpMethod.GET, "/api/articles").param("q", "5_% de " + id))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void externalImagesAndRepeatedUsernamesAreRejected() throws Exception {
        String ana = newAccount("ana");
        newAccount("luis");

        post("/api/articles", ana, """
                {"title": "T", "content": "C", "sections": [{"name": "A", "imageUrl": "http://169.254.169.254/"}]}""")
                .andExpect(status().isBadRequest());
        mvc.perform(request(HttpMethod.PUT, "/api/users/profile").param("username", "luis" + id)
                .header("Authorization", "Bearer " + ana)).andExpect(status().isBadRequest());
        mvc.perform(request(HttpMethod.PUT, "/api/users/profile").param("username", "nueva" + id)
                        .header("Authorization", "Bearer " + ana))
                .andExpect(status().isOk()).andExpect(jsonPath("$.userName").value("nueva" + id))
                .andExpect(jsonPath("$.role.name").value("USER"));
    }
}
