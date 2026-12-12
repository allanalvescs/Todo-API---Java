package com.example.todo.auth;

public interface AuthService {
    AuthTokens login(String email, String rawPassword);
}
