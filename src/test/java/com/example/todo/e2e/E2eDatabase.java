package com.example.todo.e2e;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.Collection;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;


final class E2eDatabase {

    record UserRow(UUID id, String name, String email, String passwordHash, Instant createdAt,
                   String accessToken, String refreshToken, Instant dtLastLogin) {
    }

    private final JdbcTemplate jdbc;

    E2eDatabase(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    Optional<UserRow> findUserByEmail(String email) {
        return jdbc.query(
                """
                SELECT id, name, email, password_hash, created_at, access_token, refresh_token, dt_last_login
                FROM users WHERE email = ?
                """,
                (rs, rowNum) -> new UserRow(
                    UUID.fromString(rs.getString("id")),
                    rs.getString("name"),
                    rs.getString("email"),
                    rs.getString("password_hash"),
                    toInstant(rs.getTimestamp("created_at")),
                    rs.getString("access_token"),
                    rs.getString("refresh_token"),
                    toInstant(rs.getTimestamp("dt_last_login"))),
                email)
            .stream()
            .findFirst();
    }

    int countUsersByEmail(String email) {
        Integer count = jdbc.queryForObject("SELECT COUNT(*) FROM users WHERE email = ?", Integer.class, email);
        return count == null ? 0 : count;
    }


    void deleteByEmails(Collection<String> emails) {
        for (String email : emails) {
            jdbc.update("DELETE FROM users WHERE email = ?", email);
        }
    }

    private static Instant toInstant(Timestamp timestamp) {
        return timestamp == null ? null : timestamp.toInstant();
    }
}
