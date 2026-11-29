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
    public void register(String login, String password){
        String normalizedLogin = login.trim();
        if (users.findByLogin(normalizedLogin).isPresent()){
            throw new IllegalArgumentException("Логин занят");
        }
        User user = new User();
        user.setLogin(normalizedLogin);
        user.setPassword(encoder.encode(password));
        users.save(user);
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
