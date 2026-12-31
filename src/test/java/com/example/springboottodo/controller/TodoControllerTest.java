package com.example.springboottodo.controller;

import com.example.springboottodo.entity.User;
import com.example.springboottodo.repository.UserRepository;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Percorre segurança, controller, serviço e PostgreSQL; cada teste desfaz o que gravou. */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class TodoControllerTest {

    private static final String ANA = "ana.api";
    private static final String BIA = "bia.api";

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private UserRepository userRepository;

    @BeforeEach
    void setUp() {
        userRepository.save(newUser(ANA));
        userRepository.save(newUser(BIA));
    }

    @Test
    void semLoginNaoLista() throws Exception {
        mockMvc.perform(get("/api/todos")).andExpect(status().isForbidden());
    }

    @Test
    void outraPessoaNaoLeNaoAlteraENaoApaga() throws Exception {
        String url = "/api/todos/" + createTodo(ANA, "Tarefa da Ana");

        mockMvc.perform(get(url).with(user(BIA))).andExpect(status().isNotFound());
        mockMvc.perform(json(put(url), "Alterada pela Bia").with(user(BIA))).andExpect(status().isNotFound());
        mockMvc.perform(delete(url).with(user(BIA))).andExpect(status().isNotFound());

        mockMvc.perform(get(url).with(user(ANA)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Tarefa da Ana"));
    }

    @Test
    void listaEmPaginasSoAsTarefasDaPessoa() throws Exception {
        createTodo(ANA, "Primeira");
        createTodo(ANA, "Segunda");
        createTodo(ANA, "Terceira");
        createTodo(BIA, "Tarefa da Bia");

        mockMvc.perform(get("/api/todos").param("size", "2").with(user(ANA)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(2))
                .andExpect(jsonPath("$.content[0].title").value("Terceira"))
                .andExpect(jsonPath("$.content[1].title").value("Segunda"))
                .andExpect(jsonPath("$.page.totalElements").value(3))
                .andExpect(jsonPath("$.page.totalPages").value(2));
    }

    @Test
    void limitaOTamanhoDaPaginaEIgnoraOrdenacaoDoPedido() throws Exception {
        mockMvc.perform(get("/api/todos").param("size", "5000").param("sort", "user.password").with(user(ANA)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page.size").value(100));
    }

    @Test
    void atualizacaoDevolveONovoUpdatedAt() throws Exception {
        String url = "/api/todos/" + createTodo(ANA, "Antes");
        LocalDateTime before = updatedAt(get(url));

        LocalDateTime after = updatedAt(json(put(url), "Depois"));

        assertThat(after).isAfter(before);
    }

    private Integer createTodo(String username, String title) throws Exception {
        String body = mockMvc.perform(json(post("/api/todos"), title).with(user(username)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.id");
    }

    private LocalDateTime updatedAt(MockHttpServletRequestBuilder request) throws Exception {
        String body = mockMvc.perform(request.with(user(ANA)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return LocalDateTime.parse(JsonPath.<String>read(body, "$.updatedAt"));
    }

    private static MockHttpServletRequestBuilder json(MockHttpServletRequestBuilder request, String title) {
        return request.contentType(MediaType.APPLICATION_JSON).content("{\"title\": \"" + title + "\"}");
    }

    private static User newUser(String username) {
        User user = new User();
        user.setUsername(username);
        user.setEmail(username + "@example.com");
        user.setPassword("hash");
        return user;
    }
}
