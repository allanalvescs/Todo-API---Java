package com.example.todo.auth;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.example.todo.auth.dto.LoginRequest;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class LoginRequestValidationTest {

    private static Validator validator;

    @BeforeAll
    static void setUp() {
        validator = Validation.buildDefaultValidatorFactory().getValidator();
    }

    private Set<String> invalidFields(LoginRequest request) {
        return validator.validate(request).stream()
            .map(ConstraintViolation::getPropertyPath)
            .map(Object::toString)
            .collect(Collectors.toSet());
    }

    @Test
    void shouldAcceptValidRequest() {
        assertTrue(validator.validate(new LoginRequest("maria@email.com", "12345678")).isEmpty());
    }

    @Test
    void shouldRejectBlankEmail() {
        assertEquals(Set.of("email"), invalidFields(new LoginRequest(" ", "12345678")));
    }

    @Test
    void shouldRejectNullEmail() {
        assertEquals(Set.of("email"), invalidFields(new LoginRequest(null, "12345678")));
    }

    @Test
    void shouldRejectMalformedEmail() {
        assertEquals(Set.of("email"), invalidFields(new LoginRequest("nao-e-email", "12345678")));
    }

    @Test
    void shouldRejectBlankPassword() {
        assertEquals(Set.of("password"), invalidFields(new LoginRequest("maria@email.com", "")));
    }

    @Test
    void shouldReportAllInvalidFields() {
        assertEquals(Set.of("email", "password"), invalidFields(new LoginRequest("", null)));
    }
}
