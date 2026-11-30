package com.example.todoapp;

import java.util.List;
import java.time.LocalDate;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import jakarta.validation.Valid;

@Controller
public class HomeController {

    private final TodoService todoService;
    private final TagService tagService;
    private final GamificationService gamificationService;

    public HomeController(TodoService todoService, TagService tagService, GamificationService gamificationService) {
        this.todoService = todoService;
        this.tagService = tagService;
        this.gamificationService = gamificationService;
    }

    @GetMapping("/")
    public String home(Model model) {
        model.addAttribute("title", "ToDo");
        return "index";
    }

    @GetMapping("/profile")
    public String profile(Model model) {
        model.addAttribute("profile", gamificationService.profile());
        model.addAttribute("history", gamificationService.history());
        return "profile";
    }

    @GetMapping("/todos")
    public String todos(@RequestParam(defaultValue = "") String keyword,
            @RequestParam(defaultValue = "") String category,
            @RequestParam(defaultValue = "asc") String order,
            @RequestParam(defaultValue = "false") boolean includeCompleted,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(required = false) String trash, Model model) {
        boolean trashView = "1".equals(trash);
        if (!"desc".equals(order)) {
            order = "asc";
        }
        // The page does not expose date filters, so leave the API's optional
        // date range unset for the HTML list.
        TodoService.TodoPage result = todoService.searchPage(keyword, category, order,
                includeCompleted, trashView, page);
        model.addAttribute("todos", result.todos());
        model.addAttribute("currentPage", result.currentPage());
        model.addAttribute("totalPages", result.totalPages());
        model.addAttribute("keyword", keyword);
        model.addAttribute("category", category);
        model.addAttribute("order", order);
        model.addAttribute("includeCompleted", includeCompleted);
        model.addAttribute("trash", trashView);
        model.addAttribute("today", LocalDate.now());
        return "todos";
    }

    @PostMapping("/todos/{id}/pin")
    public String togglePinned(@PathVariable Long id,
            @RequestParam(defaultValue = "") String keyword,
            @RequestParam(defaultValue = "") String category,
            @RequestParam(defaultValue = "asc") String order,
            @RequestParam(defaultValue = "false") boolean includeCompleted,
            @RequestParam(defaultValue = "1") int page,
            RedirectAttributes redirectAttributes) {
        todoService.togglePinned(id);
        redirectAttributes.addAttribute("keyword", keyword);
        redirectAttributes.addAttribute("category", category);
        redirectAttributes.addAttribute("order", "desc".equals(order) ? "desc" : "asc");
        redirectAttributes.addAttribute("includeCompleted", includeCompleted);
        redirectAttributes.addAttribute("page", page);
        return "redirect:/todos";
    }

    @GetMapping("/todos/{id}")
    public String detail(@PathVariable Long id, Model model) {
        Todo todo = todoService.findById(id);
        if (todo == null) {
            throw new org.springframework.web.server.ResponseStatusException(
                    org.springframework.http.HttpStatus.NOT_FOUND);
        }
        model.addAttribute("todo", todo);
        return "detail";
    }

    @GetMapping("/todos/{id}/delete")
    public String deleteConfirm(@PathVariable Long id, Model model, RedirectAttributes redirectAttributes) {
        Todo todo = todoService.findById(id);
        if (todo == null) {
            redirectAttributes.addFlashAttribute("message", "見つかりませんでした");
            return "redirect:/todos";
        }
        model.addAttribute("todo", todo);
        return "delete";
    }

    @PostMapping("/todos/{id}/delete")
    public String delete(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        todoService.delete(id);
        redirectAttributes.addFlashAttribute("message", "削除しました");
        return "redirect:/todos";
    }

    @PostMapping("/todos/bulk-delete")
    public String bulkDelete(@RequestParam(name = "ids", required = false) List<Long> ids,
            @RequestParam(defaultValue = "") String keyword,
            @RequestParam(defaultValue = "") String category,
            @RequestParam(defaultValue = "asc") String order,
            @RequestParam(defaultValue = "false") boolean includeCompleted,
            @RequestParam(defaultValue = "1") int page,
            RedirectAttributes redirectAttributes) {
        int deleted = todoService.deleteAll(ids);
        redirectAttributes.addFlashAttribute("message", ids == null || ids.isEmpty()
                ? "削除する項目を選択してください" : deleted + "件削除しました");
        redirectAttributes.addAttribute("keyword", keyword);
        redirectAttributes.addAttribute("category", category);
        redirectAttributes.addAttribute("order", "desc".equals(order) ? "desc" : "asc");
        redirectAttributes.addAttribute("includeCompleted", includeCompleted);
        redirectAttributes.addAttribute("page", page);
        return "redirect:/todos";
    }

    @PostMapping("/todos/bulk-status")
    public String bulkStatus(@RequestParam(name = "ids", required = false) List<Long> ids,
            @RequestParam(name = "completed") boolean completed,
            @RequestParam(defaultValue = "") String keyword,
            @RequestParam(defaultValue = "") String category,
            @RequestParam(defaultValue = "asc") String order,
            @RequestParam(defaultValue = "false") boolean includeCompleted,
            @RequestParam(defaultValue = "1") int page,
            RedirectAttributes redirectAttributes) {
        int updated = todoService.updateStatusAll(ids, completed);
        redirectAttributes.addFlashAttribute("message", ids == null || ids.isEmpty()
                ? "変更する項目を選択してください"
                : updated + "件を" + (completed ? "完了" : "未完了") + "に変更しました");
        redirectAttributes.addAttribute("keyword", keyword);
        redirectAttributes.addAttribute("category", category);
        redirectAttributes.addAttribute("order", "desc".equals(order) ? "desc" : "asc");
        redirectAttributes.addAttribute("includeCompleted", includeCompleted);
        redirectAttributes.addAttribute("page", page);
        return "redirect:/todos";
    }

    @PostMapping("/todos/{id}/restore")
    public String restore(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        todoService.restore(id);
        redirectAttributes.addFlashAttribute("message", "戻しました");
        return "redirect:/todos?trash=1";
    }

    @GetMapping("/todos/new")
    public String createForm(Model model) {
        model.addAttribute("todo", new Todo());
        return "create";
    }

    @PostMapping("/todos/confirm")
    public String confirm(@Valid @ModelAttribute("todo") Todo todo, BindingResult bindingResult, Model model) {
        todo.setTags(tagService.resolve(todo.getTagIds()));
        if (bindingResult.hasErrors()) {
            return "create";
        }
        model.addAttribute("todo", todo);
        return "create-confirm";
    }

    @PostMapping("/todos/new")
    public String revise(@ModelAttribute("todo") Todo todo, Model model) {
        todo.setTags(tagService.resolve(todo.getTagIds()));
        model.addAttribute("todo", todo);
        return "create";
    }

    @GetMapping("/todos/{id}/edit")
    public String editForm(@PathVariable Long id, Model model, RedirectAttributes redirectAttributes) {
        Todo todo = todoService.findById(id);
        if (todo == null) {
            redirectAttributes.addFlashAttribute("message", "見つかりませんでした");
            return "redirect:/todos";
        }
        model.addAttribute("todo", todo);
        model.addAttribute("id", id);
        return "edit";
    }

    @PostMapping("/todos/{id}/confirm")
    public String editConfirm(@PathVariable Long id, @Valid @ModelAttribute("todo") Todo todo,
            BindingResult bindingResult, Model model) {
        todo.setTags(tagService.resolve(todo.getTagIds()));
        if (bindingResult.hasErrors()) {
            model.addAttribute("id", id);
            return "edit";
        }
        model.addAttribute("todo", todo);
        model.addAttribute("id", id);
        return "edit-confirm";
    }

    @PostMapping("/todos/{id}/edit")
    public String editRevise(@PathVariable Long id, @ModelAttribute("todo") Todo todo, Model model) {
        todo.setTags(tagService.resolve(todo.getTagIds()));
        model.addAttribute("todo", todo);
        model.addAttribute("id", id);
        return "edit";
    }

    @PostMapping("/todos/{id}")
    public String update(@PathVariable Long id, @ModelAttribute("todo") Todo todo,
            RedirectAttributes redirectAttributes) {
        todo.setId(id);
        todoService.update(todo);
        redirectAttributes.addFlashAttribute("message", "保存しました");
        return "redirect:/todos";
    }

    @PostMapping("/todos")
    public String insert(@ModelAttribute("todo") Todo todo, RedirectAttributes redirectAttributes) {
        todoService.create(todo);
        redirectAttributes.addFlashAttribute("message", "登録しました");
        return "redirect:/todos";
    }
}
