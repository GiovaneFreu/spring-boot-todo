package com.example.springboottodo.config;

import com.example.springboottodo.entity.Role;
import com.example.springboottodo.entity.User;
import com.example.springboottodo.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AdminInitializerTest {

    @Mock
    private UserRepository userRepository;
    @Mock
    private PasswordEncoder passwordEncoder;

    @Test
    void criaOPrimeiroAdminQuandoAsVariaveisEstaoDefinidas() {
        when(passwordEncoder.encode("senha-forte")).thenReturn("hash");

        initializer("senha-forte").run(null);

        ArgumentCaptor<User> saved = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(saved.capture());
        assertEquals("chefe", saved.getValue().getUsername());
        assertEquals("chefe@email.com", saved.getValue().getEmail());
        assertEquals("hash", saved.getValue().getPassword());
        assertEquals(Role.ADMIN, saved.getValue().getRole());
    }

    @Test
    void naoCriaAdminSemSenhaDefinida() {
        initializer("").run(null);

        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void naoCriaOutroAdminQuandoJaExisteUm() {
        when(userRepository.existsByRole(Role.ADMIN)).thenReturn(true);

        initializer("senha-forte").run(null);

        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void naoPromoveContaExistente() {
        when(userRepository.existsByUsername("chefe")).thenReturn(true);

        initializer("senha-forte").run(null);

        verify(userRepository, never()).save(any(User.class));
    }

    private AdminInitializer initializer(String password) {
        return new AdminInitializer(userRepository, passwordEncoder, "chefe", "chefe@email.com", password);
    }
}
