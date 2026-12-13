package com.example.todo.user;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.example.todo.common.exception.DomainException;
import com.example.todo.user.domain.User;
import java.time.Instant;
import org.junit.jupiter.api.Test;

class UserTest {

    @Test
    void shouldCreateUserWithNormalizedEmail() {
        User user = User.create("  Maria  ", "  MARIA@Email.COM ", "hash");

        assertNotNull(user.getId());
        assertEquals("Maria", user.getName());
        assertEquals("maria@email.com", user.getEmail());
    }

    @Test
    void shouldCreateUserWithoutAuthenticationData() {
        User user = User.create("Maria", "maria@email.com", "hash");

        assertNull(user.getAccessToken());
        assertNull(user.getRefreshToken());
        assertNull(user.getDtLastLogin());
    }

    @Test
    void shouldRejectShortName() {
        assertThrows(DomainException.class, () -> User.create("A", "a@email.com", "hash"));
    }

    @Test
    void shouldRejectInvalidEmail() {
        assertThrows(DomainException.class, () -> User.create("Maria", "invalido", "hash"));
    }

    @Test
    void shouldRejectBlankPasswordHash() {
        assertThrows(DomainException.class, () -> User.create("Maria", "maria@email.com", " "));
    }

    @Test
    void shouldRegisterLoginWithTokensAndTimestamp() {
        User user = User.create("Maria", "maria@email.com", "hash");
        Instant before = Instant.now();

        user.registerLogin("access", "refresh");

        assertEquals("access", user.getAccessToken());
        assertEquals("refresh", user.getRefreshToken());
        assertNotNull(user.getDtLastLogin());
        assertFalse(user.getDtLastLogin().isBefore(before));
    }

    @Test
    void shouldRejectLoginWithBlankTokens() {
        User user = User.create("Maria", "maria@email.com", "hash");

        assertThrows(DomainException.class, () -> user.registerLogin(" ", "refresh"));
        assertThrows(DomainException.class, () -> user.registerLogin("access", null));
    }
}
