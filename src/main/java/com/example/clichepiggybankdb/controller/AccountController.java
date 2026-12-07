package com.example.clichepiggybankdb.controller;

import com.example.clichepiggybankdb.model.Account;
import com.example.clichepiggybankdb.repository.*;
import com.example.clichepiggybankdb.service.AccountService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/accounts")
@CrossOrigin(origins = "${app.cors.allowed-origins}")
public class AccountController {
    private static final Logger log = LoggerFactory.getLogger(AccountController.class);

    private final AccountService accountService;

    public AccountController(
            AccountService accountService
    ) {
        this.accountService = accountService;
    }

    @GetMapping
    public ResponseEntity<List<Account>> getAllAccounts() {
        MDC.put("requestTraceGuid", UUID.randomUUID().toString());
        log.info("Requested account list");
        return ResponseEntity.ok(new ArrayList<>(accountService.getAll()));
    }

    @GetMapping("/{id}")
    public ResponseEntity<Account> getAccount(@PathVariable UUID id) {
        MDC.put("requestTraceGuid", UUID.randomUUID().toString());
        MDC.put("accountId", id.toString());
        try {
            log.info("Requested account");
            return ResponseEntity.ok(accountService.get(id));
        } finally {
            MDC.clear();
        }
    }

    @PutMapping("/{id}/reset")
    public ResponseEntity<Account> resetAccount(@PathVariable UUID id, @RequestParam("inquirerid") UUID inquirerId) {
        MDC.put("requestTraceGuid", UUID.randomUUID().toString());
        MDC.put("accountId", id.toString());
        MDC.put("inquirerId", inquirerId.toString());
        try {
            log.info("Requested account reset");
            return ResponseEntity.ok(accountService.reset(id, inquirerId));
        } finally {
            MDC.clear();
        }
    }
}
