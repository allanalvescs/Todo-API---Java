package com.example.todo.auth;

/** Resultado de um login bem-sucedido. */
public record AuthTokens(String accessToken, String refreshToken, long expiresInSeconds) {
}
