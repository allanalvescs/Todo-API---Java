package com.example.todo.user.domain;

/**
 * Porta de saida do dominio. O dominio define O QUE precisa;
 * a infraestrutura decide COMO (JPA, Mongo, memoria...).
 */
public interface UserRepository {

    boolean existsByEmail(String email);

    User save(User user);
}
