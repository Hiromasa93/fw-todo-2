package com.example.todoapp;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class RegistrationController {
    private final JdbcTemplate jdbcTemplate;
    private final PasswordEncoder passwordEncoder;

    public RegistrationController(JdbcTemplate jdbcTemplate, PasswordEncoder passwordEncoder) {
        this.jdbcTemplate = jdbcTemplate;
        this.passwordEncoder = passwordEncoder;
    }

    @GetMapping("/register")
    public String registerForm() {
        return "register";
    }

    @PostMapping("/register")
    public String register(@RequestParam String username, @RequestParam String password,
            @RequestParam("confirmPassword") String confirmPassword, Model model,
            RedirectAttributes redirectAttributes) {
        String normalizedUsername = username.trim();
        if (normalizedUsername.isEmpty() || normalizedUsername.length() > 100) {
            model.addAttribute("error", "ユーザー名は1〜100文字で入力してください。");
            return "register";
        }
        if (password.length() < 8 || password.length() > 72) {
            model.addAttribute("error", "パスワードは8〜72文字で入力してください。");
            return "register";
        }
        if (!password.equals(confirmPassword)) {
            model.addAttribute("error", "確認用パスワードが一致しません。");
            return "register";
        }
        try {
            jdbcTemplate.update("INSERT INTO users (username, password, role) VALUES (?, ?, 'USER')",
                    normalizedUsername, passwordEncoder.encode(password));
        } catch (DuplicateKeyException ex) {
            model.addAttribute("error", "このユーザー名はすでに使われています。");
            return "register";
        }
        redirectAttributes.addFlashAttribute("registered", true);
        return "redirect:/login";
    }
}
