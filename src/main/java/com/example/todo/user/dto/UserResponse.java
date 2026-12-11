package com.example.todo.user.dto;

import com.example.todo.user.domain.User;
import java.time.Instant;
import java.util.UUID;

/** Dados do usuario devolvidos pela API (nunca inclui a senha). */
public record UserResponse(UUID id, String name, String email, Instant createdAt) {

    public static UserResponse from(User user) {
        return new UserResponse(user.getId(), user.getName(), user.getEmail(), user.getCreatedAt());
    }
}
