package com.example.todoapp;

import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;

@ControllerAdvice(annotations = org.springframework.stereotype.Controller.class)
@Order(Ordered.LOWEST_PRECEDENCE)
@Slf4j
public class GlobalExceptionHandler {
    @ExceptionHandler(TodoNotFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public String todoNotFound(TodoNotFoundException exception, Model model) {
        log.warn("Todo not found: {}", exception.getMessage());
        model.addAttribute("status", 404);
        model.addAttribute("message", "お探しのToDoは見つかりませんでした。");
        return "error";
    }

    @ExceptionHandler(Exception.class)
    @ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
    public String unexpected(Exception exception, HttpServletRequest request, Model model) {
        log.error("Unhandled web exception at {}", request.getRequestURI(), exception);
        model.addAttribute("status", 500);
        model.addAttribute("message", "予期しないエラーが発生しました。");
        return "error";
    }
}
