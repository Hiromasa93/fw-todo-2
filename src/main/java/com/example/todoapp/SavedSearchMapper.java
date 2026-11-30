package com.example.todoapp;

import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface SavedSearchMapper {
    List<SavedSearch> findAllOrderByUsage();
    SavedSearch findById(@Param("id") Long id);
    int insert(@Param("name") String name, @Param("criteriaJson") String criteriaJson);
    int incrementUseCount(@Param("id") Long id);
}
