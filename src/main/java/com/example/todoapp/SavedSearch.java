package com.example.todoapp;

public record SavedSearch(Long id, String name, String criteriaJson, int useCount) {
}
