package com.example.todoapp.api;

import java.util.List;
import com.example.todoapp.SavedSearch;
import com.example.todoapp.SavedSearchService;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/saved-searches")
public class SavedSearchApiController {
    private final SavedSearchService service;
    private final ObjectMapper objectMapper;

    public SavedSearchApiController(SavedSearchService service, ObjectMapper objectMapper) {
        this.service = service;
        this.objectMapper = objectMapper;
    }

    @GetMapping
    public List<SavedSearch> list() {
        return service.findAll();
    }

    @PostMapping
    public SavedSearch save(@RequestBody SaveRequest request) {
        String name = request.name() == null ? "" : request.name().trim();
        if (name.isEmpty() || name.length() > 100 || request.criteria() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "名前と検索条件を指定してください");
        }
        Criteria criteria = request.criteria().normalized();
        try {
            service.save(name, objectMapper.writeValueAsString(criteria));
        } catch (JacksonException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "検索条件を保存できません", e);
        }
        return service.findAll().stream().filter(item -> item.name().equals(name))
                .max((a, b) -> Long.compare(a.id(), b.id())).orElseThrow();
    }

    @PostMapping("/{id}/use")
    public Criteria use(@PathVariable Long id) {
        SavedSearch saved = service.findById(id);
        if (saved == null) throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        try {
            Criteria criteria = objectMapper.readValue(saved.criteriaJson(), Criteria.class).normalized();
            service.recordUse(id);
            return criteria;
        } catch (JacksonException | IllegalArgumentException e) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "保存済み検索を読み込めません", e);
        }
    }

    public record SaveRequest(String name, Criteria criteria) {}
    public record Criteria(String keyword, String category, String order, boolean includeCompleted, boolean trash) {
        Criteria normalized() {
            return new Criteria(keyword == null ? "" : keyword,
                    category == null ? "" : category,
                    "desc".equals(order) ? "desc" : "asc", includeCompleted, trash);
        }
    }
}
