package com.example.todo.common.exception;

/** Violacao de uma regra de negocio. Lancada pelas classes de dominio e services. */
public class DomainException extends RuntimeException {

    public DomainException(String message) {
        super(message);
    }
}
