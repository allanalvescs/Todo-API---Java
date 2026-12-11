package com.example.todo.user.infrastructure;

import com.example.todo.user.domain.User;

/** Converte entre o modelo de dominio e o modelo de persistencia. */
final class UserMapper {

    private UserMapper() {
    }

    static UserJpaEntity toEntity(User user) {
        return new UserJpaEntity(
            user.getId(), user.getName(), user.getEmail(), user.getPasswordHash(), user.getCreatedAt());
    }

    static User toDomain(UserJpaEntity entity) {
        return User.restore(
            entity.getId(), entity.getName(), entity.getEmail(), entity.getPasswordHash(), entity.getCreatedAt());
    }
}
