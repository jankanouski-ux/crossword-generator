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

    static final String CURRENT_USER = "currentUser";

    private final UserService users;

    public AccountController(UserService users) {
        this.users = users;
    }

    @GetMapping("/login")
    public String loginForm(HttpSession session, Model model) {
        remember(session, model);
        return "login";
    }

    @GetMapping("/register")
    public String registerForm(HttpSession session, Model model) {
        remember(session, model);
        return "register";
    }

    @PostMapping("/register")
    public String register(@RequestParam String login,
                           @RequestParam String password,
                           @RequestParam String passwordAgain,
                           HttpSession session,
                           Model model) {
        try {
            User user = users.register(login, password, passwordAgain);
            session.setAttribute(CURRENT_USER, user.getId());
        } catch (IllegalArgumentException e) {
            model.addAttribute("error", e.getMessage());
            model.addAttribute("login", login);
            remember(session, model);
            return "register";
        }
        return "redirect:/";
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
            model.addAttribute("login", login);
            remember(session, model);
            return "login";
        }
        return "redirect:/";
    }

    @PostMapping("/logout")
    public String logout(HttpSession session) {
        session.removeAttribute(CURRENT_USER);
        return "redirect:/";
    }

    private void remember(HttpSession session, Model model) {
        Object id = session.getAttribute(CURRENT_USER);
        if (id instanceof Long userId) {
            User user = users.findById(userId);
            if (user != null) {
                model.addAttribute("loginName", user.getLogin());
            }
        }
    }
}
