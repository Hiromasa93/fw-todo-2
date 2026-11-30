package com.example.todoapp;

import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class SavedSearchService {
    private final SavedSearchMapper mapper;

    public SavedSearchService(SavedSearchMapper mapper) {
        this.mapper = mapper;
    }

    public List<SavedSearch> findAll() {
        return mapper.findAllOrderByUsage();
    }

    public SavedSearch findById(Long id) {
        return mapper.findById(id);
    }

    public void save(String name, String criteriaJson) {
        mapper.insert(name, criteriaJson);
    }

    public void recordUse(Long id) {
        mapper.incrementUseCount(id);
    }
}
