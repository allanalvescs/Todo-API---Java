package com.example.todo.auth;

import com.example.todo.user.domain.User;

public interface TokenProvider {

    String generateAccessToken(User user);

    String generateRefreshToken(User user);

    long accessTokenExpiresInSeconds();
}
