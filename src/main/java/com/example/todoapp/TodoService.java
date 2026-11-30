package com.example.todoapp;

import java.util.List;
import java.time.LocalDate;

import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Slf4j
public class TodoService {

    private final TodoMapper todoMapper;
    private final TagMapper tagMapper;
    private final TagService tagService;
    private final GamificationService gamificationService;
    private final JdbcTemplate jdbcTemplate;
    private final TodoOwnership ownership;
    private final AuditLogService auditLogService;

    public TodoService(TodoMapper todoMapper, TagMapper tagMapper, TagService tagService,
            GamificationService gamificationService, JdbcTemplate jdbcTemplate, TodoOwnership ownership,
            AuditLogService auditLogService) {
        this.todoMapper = todoMapper;
        this.tagMapper = tagMapper;
        this.tagService = tagService;
        this.gamificationService = gamificationService;
        this.jdbcTemplate = jdbcTemplate;
        this.ownership = ownership;
        this.auditLogService = auditLogService;
    }

    @Transactional(readOnly = true)
    public List<Todo> search(String keyword, String category, String order, LocalDate from, LocalDate to) {
        return visible(todoMapper.search(keyword, category, order, from, to, true, false));
    }

    @Transactional(readOnly = true)
    public List<Todo> search(String keyword, String category, String order, LocalDate from, LocalDate to,
            boolean includeCompleted) {
        return visible(todoMapper.search(keyword, category, order, from, to, includeCompleted, false));
    }

    @Transactional(readOnly = true)
    public List<Todo> searchTrash(String keyword, String category, String order, LocalDate from, LocalDate to) {
        return visible(todoMapper.search(keyword, category, order, from, to, true, true));
    }

    @Transactional(readOnly = true)
    public TodoPage searchPage(String keyword, String category, String order,
            boolean includeCompleted, boolean trash, int page) {
        int pageSize = 10;
        boolean showCompleted = trash || includeCompleted;
        boolean admin = SecurityContextHolder.getContext().getAuthentication().getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
        if (!admin) {
            List<Todo> visibleTodos = visible(todoMapper.search(keyword, category, order, null, null, showCompleted, trash));
            int totalPages = (int) Math.max(1, (visibleTodos.size() + pageSize - 1) / pageSize);
            int currentPage = Math.max(1, Math.min(page, totalPages));
            int start = Math.min((currentPage - 1) * pageSize, visibleTodos.size());
            int end = Math.min(start + pageSize, visibleTodos.size());
            return new TodoPage(visibleTodos.subList(start, end), currentPage, totalPages);
        }
        long totalCount = todoMapper.count(keyword, category, null, null, showCompleted, trash);
        int totalPages = (int) Math.max(1, (totalCount + pageSize - 1) / pageSize);
        int currentPage = Math.max(1, Math.min(page, totalPages));
        List<Todo> todos = todoMapper.searchPage(keyword, category, order, null, null,
                showCompleted, trash, pageSize, (long) (currentPage - 1) * pageSize);
        todos = visible(todos);
        return new TodoPage(todos, currentPage, totalPages);
    }

    public record TodoPage(List<Todo> todos, int currentPage, int totalPages) {
    }

    @Transactional(readOnly = true)
    public Todo findById(Long id) {
        if (!ownership.canAccess(id)) return null;
        Todo todo = todoMapper.findById(id);
        if (todo != null) {
            todo.setTags(tagMapper.findByTodoId(id));
            todo.setTagIds(todo.getTags().stream().map(Tag::getId).toList());
        }
        return todo;
    }

    @Transactional(rollbackFor = Exception.class)
    public int create(Todo todo) {
        log.info("Creating todo id={}", todo.getId());
        String username = SecurityContextHolder.getContext().getAuthentication().getName();
        todo.setOwnerId(jdbcTemplate.queryForObject("SELECT id FROM users WHERE username = ?", Long.class, username));
        List<Tag> tags = tagService.resolve(todo.getTagIds());
        int inserted = todoMapper.insert(todo);
        saveTags(todo, tags);
        auditLogService.record("TODO_CREATED", todo.getId(), "created");
        return inserted;
    }

    @Transactional(rollbackFor = Exception.class)
    public int update(Todo todo) {
        log.info("Updating todo id={}", todo.getId());
        if (!ownership.canAccess(todo.getId())) return 0;
        Todo before = todoMapper.findByIdForUpdate(todo.getId());
        List<Tag> tags = tagService.resolve(todo.getTagIds());
        int updated = todoMapper.update(todo);
        if (updated > 0) {
            if (before != null && !Boolean.TRUE.equals(before.getCompleted()) && Boolean.TRUE.equals(todo.getCompleted())) {
                todo.setCompletedAt(java.time.LocalDateTime.now());
                gamificationService.awardCompletion(todo);
            }
            if (todo.getTagIds() != null) {
                saveTags(todo, tags);
            }
            Todo saved = todoMapper.findById(todo.getId());
            if (saved != null) {
                todo.setCompletedAt(saved.getCompletedAt());
            }
            auditLogService.record("TODO_UPDATED", todo.getId(), "updated");
        }
        return updated;
    }

    private void saveTags(Todo todo, List<Tag> tags) {
        tagMapper.deleteTodoTags(todo.getId());
        List<Long> ids = tags.stream().map(Tag::getId).toList();
        if (!ids.isEmpty()) {
            tagMapper.insertTodoTags(todo.getId(), ids);
        }
        todo.setTags(tags);
        todo.setTagIds(ids);
    }

    @Transactional(rollbackFor = Exception.class)
    public int togglePinned(Long id) {
        if (!ownership.canAccess(id)) return 0;
        int updated = todoMapper.togglePinned(id);
        if (updated > 0) auditLogService.record("TODO_PIN_TOGGLED", id, "pinned state changed");
        return updated;
    }

    @Transactional(rollbackFor = Exception.class)
    public int delete(Long id) {
        log.info("Deleting todo id={}", id);
        if (!ownership.canAccess(id)) return 0;
        int deleted = todoMapper.deleteById(id);
        if (deleted > 0) auditLogService.record("TODO_DELETED", id, "deleted");
        return deleted;
    }

    @Transactional(rollbackFor = Exception.class)
    public int deleteAll(List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return 0;
        }
        List<Long> allowed = ids.stream().filter(ownership::canAccess).toList();
        int deleted = todoMapper.deleteByIds(allowed);
        if (deleted > 0) auditLogService.record("TODO_BULK_DELETED", null, "count=" + deleted);
        return deleted;
    }

    @Transactional(rollbackFor = Exception.class)
    public int updateStatusAll(List<Long> ids, boolean completed) {
        if (ids == null || ids.isEmpty()) {
            return 0;
        }
        List<Long> allowedIds = ids.stream().filter(ownership::canAccess).toList();
        List<Todo> newlyCompleted = completed ? todoMapper.findIncompleteByIds(allowedIds) : List.of();
        int updated = todoMapper.updateStatusByIds(allowedIds, completed);
        for (Todo todo : newlyCompleted) {
            todo.setCompletedAt(java.time.LocalDateTime.now());
            gamificationService.awardCompletion(todo);
        }
        if (updated > 0) auditLogService.record("TODO_STATUS_BULK_UPDATED", null, "count=" + updated);
        return updated;
    }

    @Transactional(rollbackFor = Exception.class)
    public int restore(Long id) {
        log.info("Restoring todo id={}", id);
        if (!ownership.canAccess(id)) return 0;
        int restored = todoMapper.restoreById(id);
        if (restored > 0) auditLogService.record("TODO_RESTORED", id, "restored");
        return restored;
    }

    private List<Todo> visible(List<Todo> todos) {
        if (SecurityContextHolder.getContext().getAuthentication().getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"))) return todos;
        Long userId = jdbcTemplate.queryForObject("SELECT id FROM users WHERE username = ?", Long.class,
                SecurityContextHolder.getContext().getAuthentication().getName());
        return todos.stream().filter(todo -> userId.equals(todo.getOwnerId())).toList();
    }
}
