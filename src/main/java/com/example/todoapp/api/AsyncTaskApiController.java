package com.example.todoapp.api;

import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import com.example.todoapp.AsyncTaskService;
import com.example.todoapp.Todo;
import com.example.todoapp.TodoService;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

@RestController
@RequestMapping("/api/async")
public class AsyncTaskApiController {
    private final AsyncTaskService asyncTaskService;
    private final TodoService todoService;

    public AsyncTaskApiController(AsyncTaskService asyncTaskService, TodoService todoService) {
        this.asyncTaskService = asyncTaskService;
        this.todoService = todoService;
    }

    @PostMapping("/report")
    public ResponseEntity<AsyncTaskService.TodoReport> report() {
        // Read user-scoped data on the request thread before handing it to the worker.
        var future = asyncTaskService.generateReport(List.copyOf(todoService.search("", "", "asc", null, null)));
        try {
            return ResponseEntity.ok(future.get(5, TimeUnit.SECONDS));
        } catch (TimeoutException e) {
            future.cancel(true);
            throw new ResponseStatusException(HttpStatus.GATEWAY_TIMEOUT, "Report generation timed out", e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Report generation interrupted", e);
        } catch (ExecutionException e) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Report generation failed", e.getCause());
        }
    }

    @PostMapping("/email")
    public ResponseEntity<Void> sendEmail(@Valid @RequestBody EmailRequest request) {
        asyncTaskService.sendEmail(request.recipient(), request.subject(), request.body());
        return ResponseEntity.accepted().build();
    }

    public record EmailRequest(@NotBlank @Email String recipient, @NotBlank String subject, @NotBlank String body) {
    }
}
