package com.wiki.wiki_unitec.security;

import com.wiki.wiki_unitec.models.dtos.user.UserResponse;
import com.wiki.wiki_unitec.services.ArticlePdfService;
import com.wiki.wiki_unitec.services.ArticleService;
import com.wiki.wiki_unitec.services.AuthService;
import com.wiki.wiki_unitec.services.CloudinaryService;
import com.wiki.wiki_unitec.services.SectionService;
import com.wiki.wiki_unitec.services.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Comprueba quién puede entrar a cada ruta, con la configuración de seguridad real y sin base de datos. */
@WebMvcTest
@Import({SecurityConfig.class, JwtService.class, RateLimiter.class})
@ActiveProfiles("test")
class SecurityRulesTest {

    @Autowired MockMvc mvc;
    @Autowired JwtService jwtService;

    @MockitoBean UserDetailsServiceImpl userDetailsService;
    @MockitoBean AuthService authService;
    @MockitoBean ArticleService articleService;
    @MockitoBean ArticlePdfService pdfService;
    @MockitoBean SectionService sectionService;
    @MockitoBean UserService userService;
    @MockitoBean CloudinaryService cloudinaryService;

    private String userToken;
    private String adminToken;

    @BeforeEach
    void setUp() {
        userToken = login("user@example.com", "USER", true, 0, 0);
        adminToken = login("admin@example.com", "ADMIN", true, 0, 0);
    }

    /** Emite un token y deja la cuenta en la base con el estado y la versión indicados. */
    private String login(String email, String role, boolean active, int tokenVersion, int currentVersion) {
        var authorities = List.of(new SimpleGrantedAuthority("ROLE_" + role));
        given(userDetailsService.loadUserByUsername(email))
                .willReturn(new AppUserPrincipal(email, "hash", active, currentVersion, authorities));
        return "Bearer " + jwtService.generateToken(
                new AppUserPrincipal(email, "hash", true, tokenVersion, authorities));
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', textBlock = """
            GET | /api/users/all          |
            GET | /api/users/active       |
            PUT | /api/users/1/role       | {"roleId": 1}
            PUT | /api/users/1/status     | {"isActive": false}
            PUT | /api/users/1/password   | {"newPassword": "una-clave-nueva"}
            GET | /api/users/roles        |
            """)
    void adminRoutes(String method, String path, String body) throws Exception {
        String json = body == null ? "" : body;
        HttpMethod http = HttpMethod.valueOf(method);

        mvc.perform(request(http, path).contentType(MediaType.APPLICATION_JSON).content(json))
                .andExpect(status().isUnauthorized());
        mvc.perform(request(http, path).contentType(MediaType.APPLICATION_JSON).content(json)
                        .header("Authorization", userToken))
                .andExpect(status().isForbidden());
        verifyNoInteractions(userService, articleService);

        mvc.perform(request(http, path).contentType(MediaType.APPLICATION_JSON).content(json)
                        .header("Authorization", adminToken))
                .andExpect(status().isOk());
    }

    @Test
    void writingRequiresLogin() throws Exception {
        String article = "{\"title\": \"T\", \"content\": \"C\"}";
        mvc.perform(post("/api/articles").contentType(MediaType.APPLICATION_JSON).content(article))
                .andExpect(status().isUnauthorized());
        mvc.perform(post("/api/articles").contentType(MediaType.APPLICATION_JSON).content(article)
                        .header("Authorization", userToken))
                .andExpect(status().isCreated());
        mvc.perform(get("/api/articles/admin/all")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/articles/admin/all").header("Authorization", userToken)).andExpect(status().isOk());
        mvc.perform(get("/api/articles/1/revisions")).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/auth/logout")).andExpect(status().isUnauthorized());
    }

    @Test
    void deactivatedOrRevokedAccountsLoseAccessImmediately() throws Exception {
        String deactivated = login("inactivo@example.com", "ADMIN", false, 0, 0);
        String revoked = login("cambio@example.com", "ADMIN", true, 0, 1);

        mvc.perform(get("/api/users/me").header("Authorization", deactivated)).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/users/me").header("Authorization", revoked)).andExpect(status().isUnauthorized());
    }

    @Test
    void anInvalidTokenDoesNotBreakPublicRoutes() throws Exception {
        mvc.perform(get("/api/articles/1").header("Authorization", "Bearer basura")).andExpect(status().isOk());
        mvc.perform(get("/api/users/me").header("Authorization", "Bearer basura"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").exists());
    }

    @Test
    void invalidDataIsRejected() throws Exception {
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\": \"\", \"email\": \"no-es-correo\", \"password\": \"1\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").exists())
                .andExpect(jsonPath("$.fields.username").exists())
                .andExpect(jsonPath("$.fields.email").exists())
                .andExpect(jsonPath("$.fields.password").exists());
        verifyNoInteractions(authService);

        mvc.perform(put("/api/users/1/status").header("Authorization", adminToken)
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest());
        mvc.perform(get("/api/articles/abc")).andExpect(status().isBadRequest());
    }

    @Test
    void accountsNeverIncludeThePassword() throws Exception {
        given(userService.getUserByEmail(any())).willReturn(new UserResponse(1, "ana", "user@example.com", null,
                new UserResponse.RoleResponse(1, "USER"), true, null, null, null));

        mvc.perform(get("/api/users/me").header("Authorization", userToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.isActive").value(true))
                .andExpect(jsonPath("$.userName").value("ana"))
                .andExpect(jsonPath("$.password").doesNotExist());
    }
}
