package com.example.todo.auth;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.example.todo.user.domain.User;
import com.example.todo.user.domain.UserRepository;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

@ExtendWith(MockitoExtension.class)
class AuthServiceImplTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private TokenProvider tokenProvider;

    @InjectMocks
    private AuthServiceImpl authService;

    @Test
    void shouldLoginAndPersistTokensAndLastLogin() {
        User user = User.create("Maria", "maria@email.com", "hashed");
        when(userRepository.findByEmail("maria@email.com")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("12345678", "hashed")).thenReturn(true);
        when(tokenProvider.generateAccessToken(user)).thenReturn("access-token");
        when(tokenProvider.generateRefreshToken(user)).thenReturn("refresh-token");
        when(tokenProvider.accessTokenExpiresInSeconds()).thenReturn(900L);

        AuthTokens tokens = authService.login("  Maria@Email.com ", "12345678");

        assertEquals("access-token", tokens.accessToken());
        assertEquals("refresh-token", tokens.refreshToken());
        assertEquals(900L, tokens.expiresInSeconds());

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(captor.capture());
        User saved = captor.getValue();
        assertEquals("access-token", saved.getAccessToken());
        assertEquals("refresh-token", saved.getRefreshToken());
        assertNotNull(saved.getDtLastLogin());
    }

    @Test
    void shouldThrowWhenUserDoesNotExist() {
        when(userRepository.findByEmail("maria@email.com")).thenReturn(Optional.empty());

        assertThrows(InvalidCredentialsException.class,
            () -> authService.login("maria@email.com", "12345678"));

        verifyNoInteractions(passwordEncoder, tokenProvider);
        verify(userRepository, never()).save(any());
    }

    @Test
    void shouldThrowWhenPasswordIsWrong() {
        User user = User.create("Maria", "maria@email.com", "hashed");
        when(userRepository.findByEmail("maria@email.com")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("senha-errada", "hashed")).thenReturn(false);

        assertThrows(InvalidCredentialsException.class,
            () -> authService.login("maria@email.com", "senha-errada"));

        verifyNoInteractions(tokenProvider);
        verify(userRepository, never()).save(any());
    }
}
