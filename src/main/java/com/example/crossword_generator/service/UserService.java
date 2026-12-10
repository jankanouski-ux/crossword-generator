package com.example.crossword_generator.service;

import com.example.crossword_generator.model.User;
import com.example.crossword_generator.repository.UserRepository;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Component;

@Component
public class UserService {
    private final UserRepository users;
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();

    public UserService(UserRepository users) {
        this.users = users;
    }
    public User register(String login, String password, String passwordAgain) {
        String normalizedLogin = login.trim();
        if (password == null || password.length() < 6) {
            throw new IllegalArgumentException("Пароль короче 6 символов");
        }
        if (!password.equals(passwordAgain)) {
            throw new IllegalArgumentException("Пароли не совпадают");
        }
        if (users.findByLogin(normalizedLogin).isPresent()) {
            throw new IllegalArgumentException("Логин занят");
        }
        User user = new User();
        user.setLogin(normalizedLogin);
        user.setPassword(encoder.encode(password));
        return users.save(user);
    }
    public User login(String login, String password) {
        User user = users.findByLogin(login.trim())
                .orElseThrow(() -> new IllegalArgumentException("Неверный логин или пароль"));
        if (!encoder.matches(password, user.getPassword())) {
            throw new IllegalArgumentException("Неверный логин или пароль");
        }
        return user;
    }

    public User findById(Long id) {
        return users.findById(id).orElse(null);
    }
}
