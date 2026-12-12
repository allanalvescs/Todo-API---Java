package com.example.todo.auth;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.example.todo.user.infrastructure.UserJpaEntity;
import com.example.todo.user.infrastructure.UserJpaRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest
@AutoConfigureMockMvc
class AuthLoginIntegrationTest {

    private static final String EMAIL = "integration@email.com";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserJpaRepository userJpaRepository;

    @Test
    void shouldPersistTokensAndLastLoginInDatabaseAfterLogin() throws Exception {
        mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"name":"Maria Silva","email":"integration@email.com","password":"12345678"}
                    """))
            .andExpect(status().isCreated());

        UserJpaEntity beforeLogin = userJpaRepository.findByEmail(EMAIL).orElseThrow();
        assertNull(beforeLogin.getAccessToken());
        assertNull(beforeLogin.getRefreshToken());
        assertNull(beforeLogin.getDtLastLogin());

        Instant startedAt = Instant.now();
        MvcResult result = mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"email":"integration@email.com","password":"12345678"}
                    """))
            .andExpect(status().isOk())
            .andReturn();
        Instant finishedAt = Instant.now();

        JsonNode body = objectMapper.readTree(result.getResponse().getContentAsString());
        String accessToken = body.get("accessToken").asText();
        String refreshToken = body.get("refreshToken").asText();

        UserJpaEntity afterLogin = userJpaRepository.findByEmail(EMAIL).orElseThrow();

        assertEquals(accessToken, afterLogin.getAccessToken());
        assertEquals(refreshToken, afterLogin.getRefreshToken());
        assertNotEquals(accessToken, refreshToken);

        Instant dtLastLogin = afterLogin.getDtLastLogin();
        assertNotNull(dtLastLogin);
        assertFalse(dtLastLogin.isBefore(startedAt.minusSeconds(1)));
        assertFalse(dtLastLogin.isAfter(finishedAt.plusSeconds(1)));
    }
}
