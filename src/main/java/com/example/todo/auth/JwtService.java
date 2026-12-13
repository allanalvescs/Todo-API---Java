package com.example.todo.auth;

import com.example.todo.user.domain.User;
import io.jsonwebtoken.JwtBuilder;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import java.util.UUID;
import javax.crypto.SecretKey;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;


@Service
public class JwtService implements TokenProvider {

    public static final String TYPE_CLAIM = "type";
    public static final String ACCESS_TYPE = "access";
    public static final String REFRESH_TYPE = "refresh";

    private final SecretKey key;
    private final long accessExpirationMs;
    private final long refreshExpirationMs;

    public JwtService(@Value("${app.jwt.secret}") String secret,
                      @Value("${app.jwt.access-expiration-ms}") long accessExpirationMs,
                      @Value("${app.jwt.refresh-expiration-ms}") long refreshExpirationMs) {
        this.key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.accessExpirationMs = accessExpirationMs;
        this.refreshExpirationMs = refreshExpirationMs;
    }

    @Override
    public String generateAccessToken(User user) {
        return baseToken(user, ACCESS_TYPE, accessExpirationMs)
            .claim("email", user.getEmail())
            .compact();
    }

    @Override
    public String generateRefreshToken(User user) {
        return baseToken(user, REFRESH_TYPE, refreshExpirationMs).compact();
    }

    @Override
    public long accessTokenExpiresInSeconds() {
        return accessExpirationMs / 1000;
    }

    private JwtBuilder baseToken(User user, String type, long expirationMs) {
        Instant now = Instant.now();
        return Jwts.builder()
            .id(UUID.randomUUID().toString())
            .subject(user.getId().toString())
            .claim(TYPE_CLAIM, type)
            .issuedAt(Date.from(now))
            .expiration(Date.from(now.plusMillis(expirationMs)))
            .signWith(key);
    }
}
