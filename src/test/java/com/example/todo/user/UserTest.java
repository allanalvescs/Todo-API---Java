package com.example.todo.user;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.example.todo.common.exception.DomainException;
import com.example.todo.user.domain.User;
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
}
