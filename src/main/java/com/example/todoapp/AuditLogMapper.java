package com.example.todoapp;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface AuditLogMapper {
    int insert(@Param("eventType") String eventType, @Param("todoId") Long todoId,
            @Param("details") String details, @Param("username") String username);
}
