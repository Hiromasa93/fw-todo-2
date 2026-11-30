package com.example.todoapp;

import java.util.List;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AdminUserService {
    private final AdminUserMapper mapper;
    private final PasswordEncoder passwordEncoder;

    public AdminUserService(AdminUserMapper mapper, PasswordEncoder passwordEncoder) {
        this.mapper = mapper;
        this.passwordEncoder = passwordEncoder;
    }

    public List<AdminUser> findAll() { return mapper.findAll(); }

    @Transactional
    public void create(String username, String password) {
        String name = username == null ? "" : username.trim();
        validatePassword(password);
        if (name.isEmpty() || name.length() > 100) throw new IllegalArgumentException("ユーザー名は1〜100文字で入力してください。");
        if (mapper.countByUsername(name) > 0) throw new DuplicateKeyException("duplicate username");
        mapper.insert(name, passwordEncoder.encode(password));
    }

    @Transactional
    public void changeRole(long id, String role) {
        if (!"USER".equals(role) && !"ADMIN".equals(role)) throw new IllegalArgumentException("ロールはUSERまたはADMINを指定してください。");
        if (mapper.updateRole(id, role) == 0) throw new IllegalArgumentException("ユーザーが見つかりません。");
    }

    @Transactional
    public boolean setEnabled(long id, boolean enabled) { return mapper.updateEnabled(id, enabled) > 0; }

    @Transactional
    public void resetPassword(long id, String password) {
        validatePassword(password);
        if (mapper.updatePassword(id, passwordEncoder.encode(password)) == 0) throw new IllegalArgumentException("ユーザーが見つかりません。");
    }

    @Transactional
    public void delete(long id, String currentUsername) {
        AdminUser target = mapper.findById(id);
        if (target == null) throw new IllegalArgumentException("ユーザーが見つかりません。");
        if (target.username().equals(currentUsername)) throw new IllegalArgumentException("自分自身は削除できません。");
        mapper.deleteTodos(id);
        mapper.deleteUser(id);
    }

    private void validatePassword(String password) {
        if (password == null || password.length() < 8 || password.length() > 72)
            throw new IllegalArgumentException("パスワードは8〜72文字で入力してください。");
    }
}
