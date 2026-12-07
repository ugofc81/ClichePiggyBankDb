package com.example.clichepiggybankdb.controller;

import com.example.clichepiggybankdb.model.Sanction;
import com.example.clichepiggybankdb.service.SanctionService;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;

import java.util.*;

@RestController
@RequestMapping("/api/sanctions")
@CrossOrigin(origins = "${app.cors.allowed-origins}")
public class SanctionController {
    private static final Logger log = LoggerFactory.getLogger(SanctionController.class);

    private final SanctionService sanctionService;

    public SanctionController(
            SanctionService sanctionService
    ) {
        this.sanctionService = sanctionService;
    }

    @PostMapping
    public ResponseEntity<Sanction> createSanction(@RequestBody Sanction newSanction, @RequestParam("inquirerid") UUID inquirerId) {
        MDC.put("requestTraceGuid", UUID.randomUUID().toString());
        MDC.put("inquirerId", inquirerId.toString());
        try {
            log.info("Requested sanction creation");
            return ResponseEntity.ok(sanctionService.create(newSanction, inquirerId));
        } finally {
            MDC.clear();
        }

    }

    @GetMapping
    public ResponseEntity<Page<Sanction>> paginateSanctions(
            @RequestParam(name = "sort", defaultValue = "datetime") String sort,
            @RequestParam(name = "order", defaultValue = "desc") String order,
            @RequestParam(name = "size", defaultValue = "10") Integer size,
            @RequestParam(name = "page", defaultValue = "0") Integer page,
            @RequestParam("inquirerid") UUID inquirerId) {
        MDC.put("requestTraceGuid", UUID.randomUUID().toString());
        MDC.put("inquirerId", inquirerId.toString());
        try {
            log.info("Requested sanction pagination");
            return ResponseEntity.ok(sanctionService.getPage(sort, order, size, page, inquirerId));
        } finally {
            MDC.clear();
        }

    }

    @GetMapping("/{id}")
    public ResponseEntity<Sanction> getSanction(
            @PathVariable UUID id,  @RequestParam("inquirerid") UUID inquirerId) {
        MDC.put("requestTraceGuid", UUID.randomUUID().toString());
        MDC.put("sanctionId", id.toString());
        MDC.put("inquirerId", inquirerId.toString());
        try {
            log.info("Requested sanction");
            return ResponseEntity.ok(sanctionService.get(id, inquirerId));
        } finally {
            MDC.clear();
        }

    }

    @PostMapping("/{id}/like")
    public ResponseEntity<Sanction> likeSanction(@PathVariable UUID id, @RequestParam("inquirerid") UUID inquirerId) {
        MDC.put("requestTraceGuid", UUID.randomUUID().toString());
        MDC.put("sanctionId", id.toString());
        MDC.put("inquirerId", inquirerId.toString());
        try {
            log.info("Requested like");
            return ResponseEntity.ok(sanctionService.like(id, inquirerId));
        } finally {
            MDC.clear();
        }
    }

    @DeleteMapping("/{id}/like")
    public ResponseEntity<Sanction> unlikeSanction(@PathVariable UUID id, @RequestParam("inquirerid") UUID inquirerId) {
        MDC.put("requestTraceGuid", UUID.randomUUID().toString());
        MDC.put("sanctionId", id.toString());
        MDC.put("inquirerId", inquirerId.toString());
        try {
            log.info("Requested unlike");
            return ResponseEntity.ok(sanctionService.unlike(id, inquirerId));
        } finally {
            MDC.clear();
        }
    }
}
