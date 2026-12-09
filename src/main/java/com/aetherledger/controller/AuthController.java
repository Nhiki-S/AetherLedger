package com.aetherledger.controller;

import com.aetherledger.dto.RegisterRequest;
import com.aetherledger.entity.User;
import com.aetherledger.service.AuthService;
import jakarta.validation.Valid;

import org.springframework.web.bind.annotation.*;
import org.springframework.http.HttpStatus;
import org.springframework.security.web.csrf.CsrfToken;

import java.security.Principal;
import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService service;

    public AuthController(AuthService service) {
        this.service = service;
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Object> register(
            @Valid @RequestBody RegisterRequest request) {

        User user = service.register(request);

        return Map.of(
            "message", "Registration successful",
            "id", user.id,
            "name", user.name,
            "email", user.email,
            "role", user.role
        );
    }

    @GetMapping("/me")
    public Map<String, Object> currentUser(
            Principal principal) {

        User user = service.findByEmail(
            principal.getName()
        );

        return Map.of(
            "id", user.id,
            "name", user.name,
            "email", user.email,
            "role", user.role
        );
    }

    @GetMapping("/csrf")
    public CsrfToken csrf(CsrfToken token) {
        return token;
    }
}