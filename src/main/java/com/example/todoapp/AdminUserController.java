package com.example.todoapp;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/admin/users")
@PreAuthorize("hasRole('ADMIN')")
public class AdminUserController {
    private final JdbcTemplate jdbc;

    public AdminUserController(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @GetMapping
    public String list(Model model) {
        model.addAttribute("users", jdbc.queryForList("SELECT id, username, role FROM users ORDER BY username"));
        return "admin/users";
    }

    @PostMapping("/{id}/role")
    public String changeRole(@PathVariable long id, @RequestParam String role,
            RedirectAttributes redirect) {
        if (!"ADMIN".equals(role) && !"USER".equals(role)) {
            redirect.addFlashAttribute("message", "指定できるロールはADMINまたはUSERです。");
            return "redirect:/admin/users";
        }
        jdbc.update("UPDATE users SET role = ? WHERE id = ?", role, id);
        redirect.addFlashAttribute("message", "ロールを更新しました。");
        return "redirect:/admin/users";
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable long id, RedirectAttributes redirect) {
        Integer ownedTodos = jdbc.queryForObject("SELECT COUNT(*) FROM todos WHERE owner_id = ?", Integer.class, id);
        if (ownedTodos != null && ownedTodos > 0) {
            redirect.addFlashAttribute("message", "ToDoが登録されているユーザーは削除できません。");
            return "redirect:/admin/users";
        }
        jdbc.update("DELETE FROM users WHERE id = ?", id);
        redirect.addFlashAttribute("message", "ユーザーを削除しました。");
        return "redirect:/admin/users";
    }
}
