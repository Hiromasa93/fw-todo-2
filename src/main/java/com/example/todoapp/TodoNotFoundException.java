package com.example.todoapp;

public class TodoNotFoundException extends RuntimeException {
    public TodoNotFoundException(Long id) {
        super("ToDo が見つかりません (id=" + id + ")");
    }
}
