package com.example.todoapp;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

@ExtendWith(MockitoExtension.class)
class TodoServiceTest {
    @Mock TodoMapper todoMapper;
    @Mock TagMapper tagMapper;
    @Mock TagService tagService;
    @Mock GamificationService gamificationService;
    @Mock JdbcTemplate jdbcTemplate;
    @Mock TodoOwnership ownership;
    @Mock AuditLogService auditLogService;

    @InjectMocks TodoService todoService;

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void searchDelegatesToMapperAndFiltersToCurrentOwner() {
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                "alice", "password", List.of(new SimpleGrantedAuthority("ROLE_USER"))));
        Todo mine = new Todo();
        mine.setOwnerId(7L);
        Todo anotherUsers = new Todo();
        anotherUsers.setOwnerId(8L);
        when(todoMapper.search("plan", "work", "asc", null, null, true, false))
                .thenReturn(List.of(mine, anotherUsers));
        when(jdbcTemplate.queryForObject("SELECT id FROM users WHERE username = ?", Long.class, "alice"))
                .thenReturn(7L);

        List<Todo> result = todoService.search("plan", "work", "asc", null, null);

        assertThat(result).containsExactly(mine);
        verify(todoMapper).search("plan", "work", "asc", null, null, true, false);
        verify(jdbcTemplate).queryForObject("SELECT id FROM users WHERE username = ?", Long.class, "alice");
    }
}
