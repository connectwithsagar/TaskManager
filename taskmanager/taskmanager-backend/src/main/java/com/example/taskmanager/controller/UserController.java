package com.example.taskmanager.controller;

import com.example.taskmanager.dto.RegistrationRequest;
import com.example.taskmanager.model.User;
import com.example.taskmanager.service.UserService;
import jakarta.validation.Valid;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class UserController {
    private final UserService users;
    public UserController(UserService users) { this.users = users; }

    public record RegisteredUser(long id, String username) {}

    @PostMapping("/register")
    public ResponseEntity<RegisteredUser> register(@Valid @RequestBody RegistrationRequest request) {
        User user = users.registerUser(new User(request.username().trim(), request.email().trim(),
                request.password(), com.example.taskmanager.model.Role.ROLE_USER));
        return ResponseEntity.status(HttpStatus.CREATED).body(new RegisteredUser(user.getId(), user.getUsername()));
    }
}
