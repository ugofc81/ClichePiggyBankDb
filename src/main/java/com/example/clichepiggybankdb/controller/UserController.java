package com.example.clichepiggybankdb.controller;

import com.example.clichepiggybankdb.model.User;
import com.example.clichepiggybankdb.service.UserService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;

import java.util.*;

@RestController
@RequestMapping("/api/users")
@CrossOrigin(origins = "${app.cors.allowed-origins}")
public class UserController {
    private static final Logger log = LoggerFactory.getLogger(UserController.class);

    private final UserService userService;

    // Inject the Repository bean directly
    public UserController(
            UserService userService
    ) {
        this.userService = userService;
    }

    @GetMapping
    public ResponseEntity<List<User>> getAllUsers() {
        MDC.put("requestTraceGuid", UUID.randomUUID().toString());
        log.info("Requested user list");
        return ResponseEntity.ok(userService.getAll());// SQL: SELECT * FROM users;
    }

    @PostMapping
    public ResponseEntity<User> createUser(@RequestBody User newUser, @RequestParam("inquirerid") UUID inquirerId) {
        MDC.put("requestTraceGuid", UUID.randomUUID().toString());
        MDC.put("inquirerId", inquirerId.toString());
        try {
            log.info("Requested user creation");
            return ResponseEntity.ok(userService.create(newUser, inquirerId));
        } finally {
            MDC.clear();
        }
    }

    @PostMapping("/register")
    public ResponseEntity<User> register(@RequestBody User newUser) {
        MDC.put("requestTraceGuid", UUID.randomUUID().toString());
        log.info("Requested registration");
        return ResponseEntity.ok(userService.register(newUser));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<User> deleteUser(@PathVariable UUID id, @RequestParam("inquirerid") UUID inquirerId) {
        MDC.put("requestTraceGuid", UUID.randomUUID().toString());
        MDC.put("userId", id.toString());
        MDC.put("inquirerId", inquirerId.toString());
        try {
            log.info("Requested user delete");
            return ResponseEntity.ok(userService.delete(id, inquirerId));
        } finally {
            MDC.clear();
        }
    }

    @GetMapping("/{id}")
    public ResponseEntity<User> getUser(@PathVariable UUID id)
    {
        MDC.put("requestTraceGuid", UUID.randomUUID().toString());
        MDC.put("userId", id.toString());
        try {
            log.info("Requested user");
            return ResponseEntity.ok(userService.get(id));
        } finally {
            MDC.clear();
        }
    }
}
