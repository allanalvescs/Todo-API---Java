package com.example.todo.auth;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.example.todo.user.domain.User;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import io.jsonwebtoken.security.WeakKeyException;
import java.nio.charset.StandardCharsets;
import javax.crypto.SecretKey;
import org.junit.jupiter.api.Test;

class JwtServiceTest {

    private static final String SECRET = "chave-de-teste-com-pelo-menos-32-caracteres-123456";
    private static final long FIFTEEN_MINUTES_MS = 15 * 60 * 1000L;
    private static final long SEVEN_DAYS_MS = 7 * 24 * 60 * 60 * 1000L;

    private final JwtService jwtService = new JwtService(SECRET, FIFTEEN_MINUTES_MS, SEVEN_DAYS_MS);
    private final User user = User.create("Maria", "maria@email.com", "hash");

    private Claims parse(String token) {
        SecretKey key = Keys.hmacShaKeyFor(SECRET.getBytes(StandardCharsets.UTF_8));
        return Jwts.parser().verifyWith(key).build().parseSignedClaims(token).getPayload();
    }

    @Test
    void accessTokenShouldExpireInFifteenMinutes() {
        Claims claims = parse(jwtService.generateAccessToken(user));

        assertEquals(user.getId().toString(), claims.getSubject());
        assertEquals("maria@email.com", claims.get("email", String.class));
        assertEquals(JwtService.ACCESS_TYPE, claims.get(JwtService.TYPE_CLAIM, String.class));
        assertEquals(15 * 60, (claims.getExpiration().getTime() - claims.getIssuedAt().getTime()) / 1000);
    }

    @Test
    void refreshTokenShouldExpireInSevenDays() {
        Claims claims = parse(jwtService.generateRefreshToken(user));

        assertEquals(user.getId().toString(), claims.getSubject());
        assertEquals(JwtService.REFRESH_TYPE, claims.get(JwtService.TYPE_CLAIM, String.class));
        assertEquals(7 * 24 * 60 * 60, (claims.getExpiration().getTime() - claims.getIssuedAt().getTime()) / 1000);
    }

    @Test
    void shouldGenerateDifferentTokensEachTime() {
        assertNotEquals(jwtService.generateAccessToken(user), jwtService.generateAccessToken(user));
        assertNotEquals(jwtService.generateAccessToken(user), jwtService.generateRefreshToken(user));
    }

    @Test
    void shouldExposeAccessTokenLifetimeInSeconds() {
        assertEquals(900L, jwtService.accessTokenExpiresInSeconds());
    }

    @Test
    void tokenSignedWithAnotherKeyShouldNotBeAccepted() {
        JwtService other = new JwtService("outra-chave-totalmente-diferente-com-32-chars!", FIFTEEN_MINUTES_MS, SEVEN_DAYS_MS);
        String token = other.generateAccessToken(user);

        assertThrows(JwtException.class, () -> parse(token));
    }

    @Test
    void shouldRejectWeakSecret() {
        assertThrows(WeakKeyException.class, () -> new JwtService("curta", FIFTEEN_MINUTES_MS, SEVEN_DAYS_MS));
    }
}
