package com.example.todoapp;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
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
    private final AdminUserService users;

    public AdminUserController(AdminUserService users) {
        this.users = users;
    }

    @GetMapping
    public String list(Model model) {
        model.addAttribute("users", users.findAll());
        return "admin/users";
    }

    @PostMapping
    public String create(@RequestParam String username, @RequestParam String password,
            RedirectAttributes redirect) {
        try {
            users.create(username, password);
            redirect.addFlashAttribute("message", "ユーザーを登録しました。");
        } catch (IllegalArgumentException ex) {
            redirect.addFlashAttribute("error", ex.getMessage());
            redirect.addFlashAttribute("username", username);
        } catch (org.springframework.dao.DuplicateKeyException ex) {
            redirect.addFlashAttribute("error", "そのユーザー名は既に使われています。");
        }
        return "redirect:/admin/users";
    }

    @PostMapping("/{id}/role")
    public String changeRole(@PathVariable long id, @RequestParam String role,
            RedirectAttributes redirect) {
        try {
            users.changeRole(id, role);
            redirect.addFlashAttribute("message", "ロールを更新しました。");
        } catch (IllegalArgumentException ex) {
            redirect.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/admin/users";
    }

    @PostMapping("/{id}/enabled")
    public String changeEnabled(@PathVariable long id, @RequestParam boolean enabled,
            RedirectAttributes redirect) {
        if (users.setEnabled(id, enabled)) redirect.addFlashAttribute("message", "アカウント状態を更新しました。");
        else redirect.addFlashAttribute("error", "ユーザーが見つかりません。");
        return "redirect:/admin/users";
    }

    @PostMapping("/{id}/password")
    public String resetPassword(@PathVariable long id, @RequestParam String password,
            RedirectAttributes redirect) {
        try {
            users.resetPassword(id, password);
            redirect.addFlashAttribute("message", "パスワードをリセットしました。");
        } catch (IllegalArgumentException ex) {
            redirect.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/admin/users";
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable long id, Authentication authentication, RedirectAttributes redirect) {
        try {
            users.delete(id, authentication.getName());
            redirect.addFlashAttribute("message", "ユーザーと関連ToDoを削除しました。");
        } catch (IllegalArgumentException ex) {
            redirect.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/admin/users";
    }
}
