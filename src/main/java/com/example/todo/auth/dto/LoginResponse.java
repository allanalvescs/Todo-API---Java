package com.example.todo.auth.dto;

import com.example.todo.auth.AuthTokens;

public record LoginResponse(String accessToken, String refreshToken, String tokenType, long expiresIn) {

    public static LoginResponse from(AuthTokens tokens) {
        return new LoginResponse(tokens.accessToken(), tokens.refreshToken(), "Bearer", tokens.expiresInSeconds());
    }
}
