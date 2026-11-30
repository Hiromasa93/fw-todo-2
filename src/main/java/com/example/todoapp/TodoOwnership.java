package com.example.todoapp;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

@Component("todoOwnership")
public class TodoOwnership {
    private final JdbcTemplate jdbc;
    public TodoOwnership(JdbcTemplate jdbc) { this.jdbc = jdbc; }
    public boolean canAccess(Long id) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated()) return false;
        if (auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"))) return true;
        Long owner = jdbc.query("SELECT owner_id FROM todos WHERE id = ?", rs -> {
            if (!rs.next()) return null;
            Object value = rs.getObject(1);
            return value == null ? null : ((Number) value).longValue();
        }, id);
        Long user = jdbc.query("SELECT id FROM users WHERE username = ?", rs -> rs.next() ? rs.getLong(1) : null, auth.getName());
        return owner != null && owner.equals(user);
    }
}
