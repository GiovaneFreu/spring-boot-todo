package com.example.springboottodo.repository;

import com.example.springboottodo.config.AppConfig;
import com.example.springboottodo.entity.Todo;
import com.example.springboottodo.entity.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/** Usa o PostgreSQL configurado em application.properties; cada teste desfaz o que gravou. */
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(AppConfig.class)
class TodoRepositoryTest {

    @Autowired
    private TodoRepository todoRepository;
    @Autowired
    private TestEntityManager entityManager;

    private User ana;
    private User bia;

    @BeforeEach
    void setUp() {
        ana = entityManager.persist(newUser("ana.repo"));
        bia = entityManager.persist(newUser("bia.repo"));
    }

    @Test
    void naoEncontraTarefaDeOutraPessoa() {
        Todo daAna = entityManager.persistAndFlush(newTodo(ana, "Tarefa da Ana"));

        assertThat(todoRepository.findByIdAndUserId(daAna.getId(), bia.getId())).isEmpty();
        assertThat(todoRepository.findByIdAndUserId(daAna.getId(), ana.getId())).contains(daAna);
    }

    @Test
    void paginaSoAsTarefasDaPessoaSemRepetir() {
        for (int i = 1; i <= 5; i++) {
            entityManager.persist(newTodo(ana, "Ana " + i));
        }
        entityManager.persistAndFlush(newTodo(bia, "Bia 1"));
        Sort newestFirst = Sort.by(Sort.Direction.DESC, "createdAt", "id");

        Page<Todo> first = todoRepository.findByUserId(ana.getId(), PageRequest.of(0, 2, newestFirst));
        Page<Todo> last = todoRepository.findByUserId(ana.getId(), PageRequest.of(2, 2, newestFirst));

        assertThat(titles(first)).containsExactly("Ana 5", "Ana 4");
        assertThat(titles(last)).containsExactly("Ana 1");
        assertThat(first.getTotalElements()).isEqualTo(5);
        assertThat(first.getTotalPages()).isEqualTo(3);
    }

    @Test
    void updatedAtSoMudaNoFlush() {
        Todo todo = entityManager.persistAndFlush(newTodo(ana, "Antes"));
        LocalDateTime original = todo.getUpdatedAt();

        todo.setTitle("Depois");
        assertThat(todoRepository.save(todo).getUpdatedAt()).isEqualTo(original);
        assertThat(todoRepository.saveAndFlush(todo).getUpdatedAt()).isAfter(original);
    }

    private static List<String> titles(Page<Todo> page) {
        return page.map(Todo::getTitle).getContent();
    }

    private static User newUser(String username) {
        User user = new User();
        user.setUsername(username);
        user.setEmail(username + "@example.com");
        user.setPassword("hash");
        return user;
    }

    private static Todo newTodo(User user, String title) {
        Todo todo = new Todo();
        todo.setUser(user);
        todo.setTitle(title);
        return todo;
    }
}
