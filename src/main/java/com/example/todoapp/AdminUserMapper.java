package com.example.todoapp;

import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface AdminUserMapper {
    List<AdminUser> findAll();
    AdminUser findById(@Param("id") long id);
    int countByUsername(@Param("username") String username);
    int insert(@Param("username") String username, @Param("password") String password);
    int updateRole(@Param("id") long id, @Param("role") String role);
    int updateEnabled(@Param("id") long id, @Param("enabled") boolean enabled);
    int updatePassword(@Param("id") long id, @Param("password") String password);
    int deleteTodos(@Param("id") long id);
    int deleteUser(@Param("id") long id);
}
