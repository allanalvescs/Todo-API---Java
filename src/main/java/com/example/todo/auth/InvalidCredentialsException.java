package com.example.todo.auth;

import com.example.todo.common.exception.DomainException;

public class InvalidCredentialsException extends DomainException {

    public InvalidCredentialsException() {
        super("E-mail ou senha invalidos");
    }
}
