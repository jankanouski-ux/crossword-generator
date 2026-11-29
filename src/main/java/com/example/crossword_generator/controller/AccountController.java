package com.example.crossword_generator.controller;

import com.example.crossword_generator.model.User;
import com.example.crossword_generator.service.UserService;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
public class AccountController {

    private final UserService users;

    public AccountController(UserService users) {
        this.users = users;
    }

    @PostMapping("/register")
    public String register(@RequestParam String login,
                           @RequestParam String password,
                           Model model) {
        try {
            users.register(login, password);
        } catch (IllegalArgumentException e) {
            model.addAttribute("error", e.getMessage());
            return "personalPage";
        }
        return "redirect:/register?ok";
    }

    static final String CURRENT_USER = "currentUser";

    @GetMapping({"/register", "/login"})
    public String form(@RequestParam(required = false) String ok,
                       HttpSession session,
                       Model model) {
        model.addAttribute("ok", ok != null);
        Object id = session.getAttribute(CURRENT_USER);
        if (id instanceof Long userId) {
            User user = users.findById(userId);
            if (user != null) {
                model.addAttribute("loginName", user.getLogin());
            }
        }
        return "personalPage";
    }

    @PostMapping("/login")
    public String login(@RequestParam String login,
                        @RequestParam String password,
                        HttpSession session,
                        Model model) {
        try {
            User user = users.login(login, password);
            session.setAttribute(CURRENT_USER, user.getId());
        } catch (IllegalArgumentException e) {
            model.addAttribute("error", e.getMessage());
            return "personalPage";
        }
        return "redirect:/register";
    }
}