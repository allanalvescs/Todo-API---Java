package com.example.todo.user;

import com.example.todo.user.domain.User;

public interface UserService {

    /**
     * Cadastra um novo usuario.
     *
     * @throws com.example.todo.user.domain.EmailAlreadyExistsException se o e-mail ja estiver em uso
     */
    User register(String name, String email, String rawPassword);
}
