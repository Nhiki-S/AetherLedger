package com.aetherledger.controller;

import com.aetherledger.dto.*;
import com.aetherledger.entity.*;
import com.aetherledger.service.*;

import jakarta.validation.Valid;

import org.springframework.web.bind.annotation.*;
import org.springframework.http.HttpStatus;

import java.security.Principal;
import java.util.*;

@RestController
@RequestMapping("/api")
public class RequestController {

    private final RequestService service;
    private final AuthService auth;

    public RequestController(
            RequestService service,
            AuthService auth) {

        this.service = service;
        this.auth = auth;
    }

    private User currentUser(Principal principal) {
        return auth.findByEmail(principal.getName());
    }

    @PostMapping("/requests")
    @ResponseStatus(HttpStatus.CREATED)
    public ServiceRequest create(
            @Valid @RequestBody CreateRequest input,
            Principal principal) {

        return service.create(
            input, currentUser(principal)
        );
    }

    @GetMapping("/requests")
    public List<ServiceRequest> list(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String priority,
            @RequestParam(required = false) String search,
            Principal principal) {

        return service.list(
            currentUser(principal),
            status, priority, search
        );
    }

    @GetMapping("/requests/{id}")
    public ServiceRequest get(
            @PathVariable Long id,
            Principal principal) {

        return service.get(
            id, currentUser(principal)
        );
    }

    @PutMapping("/requests/{id}/assign/{userId}")
    public ServiceRequest assign(
            @PathVariable Long id,
            @PathVariable Long userId,
            Principal principal) {

        return service.assign(
            id, userId, currentUser(principal)
        );
    }

    @PutMapping("/requests/{id}/status")
    public ServiceRequest updateStatus(
            @PathVariable Long id,
            @Valid @RequestBody UpdateStatus input,
            Principal principal) {

        return service.updateStatus(
            id, input.status(),
            currentUser(principal)
        );
    }

    @GetMapping("/requests/{id}/audit")
    public List<AuditLog> history(
            @PathVariable Long id,
            Principal principal) {

        return service.history(
            id, currentUser(principal)
        );
    }

    @GetMapping("/dashboard")
    public Map<String, Long> dashboard(
            Principal principal) {

        return service.dashboard(
            currentUser(principal)
        );
    }

    @GetMapping("/users")
    public List<Map<String, Object>> users(
            Principal principal) {

        return service.listUsers(
            currentUser(principal)
        );
    }
}