package com.example.springboottodo.service;

import com.example.springboottodo.dto.TodoRequestDto;
import com.example.springboottodo.dto.TodoResponseDto;
import com.example.springboottodo.entity.Todo;
import com.example.springboottodo.entity.User;
import com.example.springboottodo.exception.ResourceNotFoundException;
import com.example.springboottodo.repository.TodoRepository;
import com.example.springboottodo.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.modelmapper.ModelMapper;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class TodoService {

    // O id desempata tarefas criadas no mesmo instante, para nenhuma se repetir entre páginas
    private static final Sort NEWEST_FIRST = Sort.by(Sort.Direction.DESC, "createdAt", "id");

    private final TodoRepository todoRepository;
    private final UserRepository userRepository;
    private final ModelMapper modelMapper;

    public Page<TodoResponseDto> getAllTodos(Pageable pageable) {
        User currentUser = getCurrentUser();
        Pageable newestFirst = PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(), NEWEST_FIRST);
        return todoRepository.findByUserId(currentUser.getId(), newestFirst)
                .map(todo -> modelMapper.map(todo, TodoResponseDto.class));
    }

    public TodoResponseDto getTodoById(Long id) {
        User currentUser = getCurrentUser();
        Todo todo = todoRepository.findByIdAndUserId(id, currentUser.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Todo não encontrado"));
        return modelMapper.map(todo, TodoResponseDto.class);
    }

    public TodoResponseDto createTodo(TodoRequestDto todoRequest) {
        User currentUser = getCurrentUser();

        Todo todo = modelMapper.map(todoRequest, Todo.class);
        todo.setUser(currentUser);

        Todo savedTodo = todoRepository.save(todo);
        return modelMapper.map(savedTodo, TodoResponseDto.class);
    }

    public TodoResponseDto updateTodo(Long id, TodoRequestDto todoRequest) {
        User currentUser = getCurrentUser();
        Todo todo = todoRepository.findByIdAndUserId(id, currentUser.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Todo não encontrado"));

        todo.setTitle(todoRequest.getTitle());
        todo.setDescription(todoRequest.getDescription());
        todo.setCompleted(todoRequest.getCompleted());

        // O updatedAt só muda no flush; sem ele, a resposta sairia com a data antiga
        Todo updatedTodo = todoRepository.saveAndFlush(todo);
        return modelMapper.map(updatedTodo, TodoResponseDto.class);
    }

    public void deleteTodo(Long id) {
        User currentUser = getCurrentUser();
        if (!todoRepository.findByIdAndUserId(id, currentUser.getId()).isPresent()) {
            throw new ResourceNotFoundException("Todo não encontrado");
        }
        todoRepository.deleteByIdAndUserId(id, currentUser.getId());
    }

    private User getCurrentUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        String username = authentication.getName();
        return userRepository.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("Usuário não encontrado"));
    }
}