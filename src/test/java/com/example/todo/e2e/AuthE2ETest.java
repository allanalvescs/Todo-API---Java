package com.example.todo.e2e;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.example.todo.e2e.E2eClient.ApiResponse;
import com.example.todo.e2e.E2eDatabase.UserRow;
import com.fasterxml.jackson.databind.JsonNode;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.JdbcTemplate;


@Tag("e2e")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class AuthE2ETest {

    private static final String REGISTER_PATH = "/api/auth/register";
    private static final String LOGIN_PATH = "/api/auth/login";

    private static final String EMAIL = "jonhDoe@gmail.com";
    private static final String STORED_EMAIL = "jonhdoe@gmail.com";
    private static final String PASSWORD = "12345678";

    private static final String INVALID_PAYLOAD_EMAIL = "invalid.payload@gmail.com";
    private static final String UNKNOWN_EMAIL = "unknown.user@gmail.com";

    private static final Set<String> SUITE_EMAILS = Set.of(STORED_EMAIL, INVALID_PAYLOAD_EMAIL, UNKNOWN_EMAIL);

    private static final String INVALID_CREDENTIALS_MESSAGE = "E-mail ou senha invalidos";

    @LocalServerPort
    private int port;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Value("${app.jwt.secret}")
    private String jwtSecret;

    private E2eClient api;
    private E2eDatabase db;

    private boolean suiteOwnsData = false;


    @BeforeAll
    void setUpSuite() {
        api = new E2eClient(port);
        db = new E2eDatabase(jdbcTemplate);

        for (String email : SUITE_EMAILS) {
            assertEquals(0, db.countUsersByEmail(email),
                "Ja existe um usuario com o e-mail " + email + " no banco. "
                    + "A suite E2E nao apaga dados preexistentes e foi interrompida.");
        }
        suiteOwnsData = true;
    }

    @AfterEach
    void cleanUpAfterEachTest() {
        if (suiteOwnsData) {
            db.deleteByEmails(SUITE_EMAILS);
        }
    }

    @AfterAll
    void cleanUpSuite() {
        if (!suiteOwnsData) {
            return;
        }
        db.deleteByEmails(SUITE_EMAILS);

        for (String email : SUITE_EMAILS) {
            assertEquals(0, db.countUsersByEmail(email), "A limpeza deixou registros para " + email);
        }
    }


    @Test
    @DisplayName("register: cadastra o usuario com sucesso (201) e persiste no banco")
    void shouldRegisterUserSuccessfully() {
        ApiResponse response = api.post(REGISTER_PATH, payload("John Doe", EMAIL, PASSWORD));

        assertEquals(201, response.status());
        assertTrue(response.contentType().startsWith("application/json"));
        JsonNode body = response.body();
        UUID responseId = UUID.fromString(body.get("id").asText());
        assertEquals("John Doe", body.get("name").asText());
        assertEquals(STORED_EMAIL, body.get("email").asText());
        assertFalse(body.path("createdAt").isMissingNode());
        assertFalse(body.has("password"), "A senha nao pode ser devolvida");
        assertFalse(body.has("passwordHash"), "O hash da senha nao pode ser devolvido");

        assertEquals(1, db.countUsersByEmail(STORED_EMAIL));
        UserRow row = findUser(STORED_EMAIL);
        assertEquals(responseId, row.id());
        assertEquals("John Doe", row.name());
        assertTrue(EMAIL.equalsIgnoreCase(row.email()), "O usuario deve ser gravado com o e-mail enviado");
        assertNotEquals(PASSWORD, row.passwordHash(), "A senha nao pode ser gravada em texto puro");
        assertTrue(row.passwordHash().startsWith("$2"), "A senha deve ser gravada com hash BCrypt");
        assertNotNull(row.createdAt());
        assertNull(row.accessToken());
        assertNull(row.refreshToken());
        assertNull(row.dtLastLogin());
    }

    @Test
    @DisplayName("register: rejeita e-mail ja cadastrado (409) sem alterar o usuario existente")
    void shouldRejectRegistrationWithDuplicatedEmail() {
        UserRow original = registerJohnDoe();

        ApiResponse response = api.post(REGISTER_PATH, payload("Jane Doe", EMAIL, "outraSenha123"));

        assertEquals(409, response.status());
        assertEquals(409, response.body().get("status").asInt());
        assertTrue(response.body().get("message").asText().contains(STORED_EMAIL));

        assertEquals(1, db.countUsersByEmail(STORED_EMAIL));
        UserRow current = findUser(STORED_EMAIL);
        assertEquals(original.id(), current.id());
        assertEquals("John Doe", current.name());
        assertEquals(original.passwordHash(), current.passwordHash());
    }

    @Test
    @DisplayName("register: rejeita payload invalido (400) e nao grava nada")
    void shouldRejectRegistrationWithInvalidPayload() {
        ApiResponse response = api.post(REGISTER_PATH, payload(" ", INVALID_PAYLOAD_EMAIL, "123"));

        assertEquals(400, response.status());
        assertEquals(400, response.body().get("status").asInt());
        assertEquals("Dados invalidos", response.body().get("message").asText());
        assertTrue(response.body().path("errors").has("name"));
        assertTrue(response.body().path("errors").has("password"));

        assertEquals(0, db.countUsersByEmail(INVALID_PAYLOAD_EMAIL));
    }

    @Test
    @DisplayName("login: autentica (200), devolve JWTs validos e persiste tokens e dt_last_login")
    void shouldLoginSuccessfullyAndPersistAuthenticationData() {
        UserRow registered = registerJohnDoe();

        Instant startedAt = Instant.now();
        ApiResponse response = api.post(LOGIN_PATH, payload(null, EMAIL, PASSWORD));
        Instant finishedAt = Instant.now();

        assertEquals(200, response.status());
        assertTrue(response.contentType().startsWith("application/json"));
        JsonNode body = response.body();
        String accessToken = body.get("accessToken").asText();
        String refreshToken = body.get("refreshToken").asText();
        assertFalse(accessToken.isBlank());
        assertFalse(refreshToken.isBlank());
        assertNotEquals(accessToken, refreshToken);
        assertEquals("Bearer", body.get("tokenType").asText());
        assertEquals(900, body.get("expiresIn").asLong());

        Claims access = parseClaims(accessToken);
        assertEquals(registered.id().toString(), access.getSubject());
        assertEquals("access", access.get("type", String.class));
        assertEquals(STORED_EMAIL, access.get("email", String.class));
        assertEquals(Duration.ofMinutes(15).toSeconds(), lifetimeInSeconds(access));

        Claims refresh = parseClaims(refreshToken);
        assertEquals(registered.id().toString(), refresh.getSubject());
        assertEquals("refresh", refresh.get("type", String.class));
        assertEquals(Duration.ofDays(7).toSeconds(), lifetimeInSeconds(refresh));

        UserRow row = findUser(STORED_EMAIL);
        assertEquals(accessToken, row.accessToken());
        assertEquals(refreshToken, row.refreshToken());
        assertNotNull(row.dtLastLogin());
        assertFalse(row.dtLastLogin().isBefore(startedAt.minusSeconds(1)));
        assertFalse(row.dtLastLogin().isAfter(finishedAt.plusSeconds(1)));
        assertEquals(registered.passwordHash(), row.passwordHash(), "O login nao deve alterar a senha");
    }

    @Test
    @DisplayName("login: um novo login substitui os tokens e atualiza dt_last_login no banco")
    void shouldReplaceTokensAndLastLoginOnNewLogin() {
        registerJohnDoe();

        ApiResponse first = api.post(LOGIN_PATH, payload(null, EMAIL, PASSWORD));
        assertEquals(200, first.status());
        UserRow afterFirst = findUser(STORED_EMAIL);

        ApiResponse second = api.post(LOGIN_PATH, payload(null, EMAIL, PASSWORD));
        assertEquals(200, second.status());
        UserRow afterSecond = findUser(STORED_EMAIL);

        assertNotEquals(afterFirst.accessToken(), afterSecond.accessToken());
        assertNotEquals(afterFirst.refreshToken(), afterSecond.refreshToken());
        assertEquals(second.body().get("accessToken").asText(), afterSecond.accessToken());
        assertEquals(second.body().get("refreshToken").asText(), afterSecond.refreshToken());
        assertFalse(afterSecond.dtLastLogin().isBefore(afterFirst.dtLastLogin()));
    }

    @Test
    @DisplayName("login: senha incorreta retorna 401 e nao grava tokens")
    void shouldRejectLoginWithWrongPassword() {
        registerJohnDoe();

        ApiResponse response = api.post(LOGIN_PATH, payload(null, EMAIL, "senhaErrada123"));

        assertEquals(401, response.status());
        assertEquals(401, response.body().get("status").asInt());
        assertEquals(INVALID_CREDENTIALS_MESSAGE, response.body().get("message").asText());
        assertFalse(response.body().has("accessToken"));
        assertFalse(response.body().has("refreshToken"));

        UserRow row = findUser(STORED_EMAIL);
        assertNull(row.accessToken());
        assertNull(row.refreshToken());
        assertNull(row.dtLastLogin());
    }

    @Test
    @DisplayName("login: e-mail inexistente retorna 401 com a mesma mensagem e nao cria usuario")
    void shouldRejectLoginWithUnknownEmail() {
        ApiResponse response = api.post(LOGIN_PATH, payload(null, UNKNOWN_EMAIL, PASSWORD));

        assertEquals(401, response.status());
        assertEquals(INVALID_CREDENTIALS_MESSAGE, response.body().get("message").asText());
        assertEquals(0, db.countUsersByEmail(UNKNOWN_EMAIL));
    }

    private UserRow registerJohnDoe() {
        ApiResponse response = api.post(REGISTER_PATH, payload("John Doe", EMAIL, PASSWORD));
        assertEquals(201, response.status(), "Falha ao preparar o usuario de teste");
        return findUser(STORED_EMAIL);
    }

    private UserRow findUser(String email) {
        return db.findUserByEmail(email)
            .orElseThrow(() -> new AssertionError("Usuario nao encontrado no banco: " + email));
    }

    private Claims parseClaims(String token) {
        return Jwts.parser()
            .verifyWith(Keys.hmacShaKeyFor(jwtSecret.getBytes(StandardCharsets.UTF_8)))
            .build()
            .parseSignedClaims(token)
            .getPayload();
    }

    private static long lifetimeInSeconds(Claims claims) {
        return (claims.getExpiration().getTime() - claims.getIssuedAt().getTime()) / 1000;
    }

    private static Map<String, String> payload(String name, String email, String password) {
        Map<String, String> payload = new LinkedHashMap<>();
        if (name != null) {
            payload.put("name", name);
        }
        payload.put("email", email);
        payload.put("password", password);
        return payload;
    }
}
