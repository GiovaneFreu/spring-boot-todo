package com.example.springboottodo.controller;

import com.example.springboottodo.entity.Role;
import com.example.springboottodo.entity.User;
import com.example.springboottodo.repository.UserRepository;
import com.example.springboottodo.security.JwtUtil;
import com.example.springboottodo.service.AuthService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.modelmapper.ModelMapper;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class AuthControllerTest {

    @Mock
    private UserRepository userRepository;
    @Mock
    private PasswordEncoder passwordEncoder;
    @Mock
    private JwtUtil jwtUtil;
    @Mock
    private AuthenticationManager authenticationManager;
    @Mock
    private UserDetailsService userDetailsService;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        AuthService authService = new AuthService(userRepository, passwordEncoder, jwtUtil,
                authenticationManager, userDetailsService, new ModelMapper());
        mockMvc = MockMvcBuilders.standaloneSetup(new AuthController(authService)).build();
    }

    @Test
    void cadastroPublicoIgnoraRoleAdminEnviadaNoPedido() throws Exception {
        assertCadastroCriaUser("""
                {"username": "invasor", "email": "invasor@email.com", "password": "senha123", "role": "ADMIN"}
                """);
    }

    @Test
    void cadastroPublicoSemRoleCriaUser() throws Exception {
        assertCadastroCriaUser("""
                {"username": "joao123", "email": "joao@email.com", "password": "senha123"}
                """);
    }

    @Test
    void cadastroPublicoContinuaValidandoOsDados() throws Exception {
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"username": "jo", "email": "invalido", "password": "123"}
                                """))
                .andExpect(status().isBadRequest());

        verify(userRepository, never()).save(any(User.class));
    }

    private void assertCadastroCriaUser(String json) throws Exception {
        when(passwordEncoder.encode("senha123")).thenReturn("hash");
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(jwtUtil.generateToken(any())).thenReturn("token");

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.user.role").value("USER"));

        ArgumentCaptor<User> saved = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(saved.capture());
        assertEquals(Role.USER, saved.getValue().getRole());
        assertEquals("hash", saved.getValue().getPassword());
    }
}
