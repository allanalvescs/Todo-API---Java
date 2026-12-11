package com.example.todo.user.domain;

import com.example.todo.common.exception.DomainException;
import java.time.Instant;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * Entidade de dominio. Concentra as regras de negocio do usuario.
 * Nao conhece JPA, Spring nem HTTP.
 */
public class User {

    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");
    private static final int NAME_MIN_LENGTH = 2;

    private final UUID id;
    private final String name;
    private final String email;
    private final String passwordHash;
    private final Instant createdAt;

    private User(UUID id, String name, String email, String passwordHash, Instant createdAt) {
        this.id = id;
        this.name = name;
        this.email = email;
        this.passwordHash = passwordHash;
        this.createdAt = createdAt;
    }

    /** Cria um NOVO usuario, aplicando todas as regras de negocio. */
    public static User create(String name, String email, String passwordHash) {
        if (name == null || name.trim().length() < NAME_MIN_LENGTH) {
            throw new DomainException("O nome deve ter ao menos " + NAME_MIN_LENGTH + " caracteres");
        }
        String normalizedEmail = normalizeEmail(email);
        if (!EMAIL_PATTERN.matcher(normalizedEmail).matches()) {
            throw new DomainException("E-mail invalido");
        }
        if (passwordHash == null || passwordHash.isBlank()) {
            throw new DomainException("A senha deve ser informada (hash)");
        }
        return new User(UUID.randomUUID(), name.trim(), normalizedEmail, passwordHash, Instant.now());
    }

    /** Reconstroi um usuario ja existente (vindo do banco), sem rodar regras de criacao. */
    public static User restore(UUID id, String name, String email, String passwordHash, Instant createdAt) {
        return new User(id, name, email, passwordHash, createdAt);
    }

    /** Regra: e-mails sao armazenados sem espacos e em minusculo. */
    public static String normalizeEmail(String email) {
        if (email == null || email.isBlank()) {
            throw new DomainException("E-mail invalido");
        }
        return email.trim().toLowerCase();
    }

    public UUID getId() { return id; }
    public String getName() { return name; }
    public String getEmail() { return email; }
    public String getPasswordHash() { return passwordHash; }
    public Instant getCreatedAt() { return createdAt; }
}
