package com.example.todoapp.api;

import java.net.URI;
import java.util.List;
import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.validation.BindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import com.example.todoapp.Todo;
import com.example.todoapp.TodoService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/todo")
public class TodoCrudApiController {
    private final TodoService todoService;

    public TodoCrudApiController(TodoService todoService) {
        this.todoService = todoService;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<TodoDto>>> list() {
        List<TodoDto> todos = todoService.search("", "", "asc", null, null).stream()
                .map(TodoDto::from).toList();
        return ResponseEntity.ok(ApiResponse.success("ToDo一覧を取得しました", todos));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<?>> get(@PathVariable Long id) {
        Todo todo = todoService.findById(id);
        if (todo == null) return ResponseEntity.status(404).body(ApiResponse.failure("ToDoが見つかりません"));
        return ResponseEntity.ok(ApiResponse.success("ToDoを取得しました", TodoDto.from(todo)));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<?>> create(@Valid @RequestBody TodoRequest request, BindingResult errors) {
        if (errors.hasErrors()) return badRequest(errors);
        Todo todo = toTodo(request);
        if (todo.getCompleted() == null) todo.setCompleted(false);
        todoService.create(todo);
        Todo created = todoService.findById(todo.getId());
        URI location = ServletUriComponentsBuilder.fromCurrentRequest().path("/{id}")
                .buildAndExpand(todo.getId()).toUri();
        return ResponseEntity.created(location).body(ApiResponse.success("ToDoを作成しました", TodoDto.from(created)));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<?>> update(@PathVariable Long id, @Valid @RequestBody TodoRequest request,
            BindingResult errors) {
        if (errors.hasErrors()) return badRequest(errors);
        if (todoService.findById(id) == null) return ResponseEntity.status(404).body(ApiResponse.failure("ToDoが見つかりません"));
        Todo todo = toTodo(request);
        todo.setId(id);
        if (todoService.update(todo) == 0) return ResponseEntity.status(404).body(ApiResponse.failure("ToDoが見つかりません"));
        return ResponseEntity.ok(ApiResponse.success("ToDoを更新しました", TodoDto.from(todoService.findById(id))));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> delete(@PathVariable Long id) {
        if (todoService.findById(id) == null || todoService.delete(id) == 0)
            return ResponseEntity.status(404).body(ApiResponse.failure("ToDoが見つかりません"));
        return ResponseEntity.noContent().build();
    }

    private Todo toTodo(TodoRequest request) {
        Todo todo = new Todo();
        todo.setTitle(request.getTitle());
        todo.setDetail(request.getDetail());
        todo.setCategory(request.getCategory());
        todo.setPriority(request.getPriority());
        todo.setDueDate(request.getDueDate());
        todo.setCompleted(request.getCompleted());
        return todo;
    }

    private ResponseEntity<ApiResponse<?>> badRequest(BindingResult errors) {
        List<Map<String, String>> details = errors.getFieldErrors().stream().map(this::fieldError).toList();
        return ResponseEntity.badRequest().body(ApiResponse.failure("入力内容に誤りがあります: " + details));
    }

    private Map<String, String> fieldError(FieldError error) {
        return Map.of("field", error.getField(), "message", error.getDefaultMessage() == null ? "不正な値です" : error.getDefaultMessage());
    }
}
