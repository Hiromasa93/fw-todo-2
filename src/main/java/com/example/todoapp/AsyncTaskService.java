package com.example.todoapp;

import java.time.Instant;
import java.util.List;
import java.util.concurrent.CompletableFuture;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

@Service
public class AsyncTaskService {
    private static final Logger log = LoggerFactory.getLogger(AsyncTaskService.class);

    /** Replace the log statement with the application's mail provider integration. */
    @Async("emailExecutor")
    public void sendEmail(String recipient, String subject, String body) {
        log.info("Sending email to {}: {} ({} characters)", recipient, subject, body.length());
    }

    @Async("taskExecutor")
    public CompletableFuture<TodoReport> generateReport(List<Todo> todos) {
        long completed = todos.stream().filter(todo -> Boolean.TRUE.equals(todo.getCompleted())).count();
        long pending = todos.size() - completed;
        TodoReport report = new TodoReport(todos.size(), completed, pending, Instant.now());
        return CompletableFuture.completedFuture(report);
    }

    public record TodoReport(long total, long completed, long pending, Instant generatedAt) {
    }
}
