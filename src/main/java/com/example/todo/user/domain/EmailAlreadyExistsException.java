package com.example.todo.user.domain;

import com.example.todo.common.exception.DomainException;

public class EmailAlreadyExistsException extends DomainException {

    public EmailAlreadyExistsException(String email) {
        super("Ja existe um usuario cadastrado com o e-mail " + email);
    }
}
