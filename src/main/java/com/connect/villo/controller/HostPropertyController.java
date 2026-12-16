package com.connect.villo.controller;

import com.connect.villo.dto.HostPropertyResponse;
import com.connect.villo.dto.PropertyCreateRequest;
import com.connect.villo.dto.PropertyStatusUpdateRequest;
import com.connect.villo.security.AuthUser;
import com.connect.villo.service.HostPropertyService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Host-only property management. All endpoints require a HOST JWT
 * and operate on the caller identified by the token (never a client-sent hostId).
 */
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
@PreAuthorize("hasRole('HOST')")
public class HostPropertyController {

    private final HostPropertyService hostPropertyService;

    /** POST /api/properties — create a property; starts as DRAFT. */
    @PostMapping("/properties")
    public ResponseEntity<HostPropertyResponse> create(@Valid @RequestBody PropertyCreateRequest req,
                                                        @AuthenticationPrincipal AuthUser user) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(hostPropertyService.create(req, user.id()));
    }

    /** PUT /api/properties/{id} — update own property (editable fields only). */
    @PutMapping("/properties/{id}")
    public ResponseEntity<HostPropertyResponse> update(@PathVariable Long id,
                                                        @Valid @RequestBody PropertyCreateRequest req,
                                                        @AuthenticationPrincipal AuthUser user) {
        return ResponseEntity.ok(hostPropertyService.update(id, req, user.id()));
    }

    /** PATCH /api/properties/{id}/status — DRAFT -> ACTIVE/INACTIVE, ACTIVE -> INACTIVE, INACTIVE -> ACTIVE. */
    @PatchMapping("/properties/{id}/status")
    public ResponseEntity<HostPropertyResponse> updateStatus(@PathVariable Long id,
                                                              @Valid @RequestBody PropertyStatusUpdateRequest req,
                                                              @AuthenticationPrincipal AuthUser user) {
        return ResponseEntity.ok(hostPropertyService.updateStatus(id, req.status(), user.id()));
    }

    /** GET /api/host/properties — all own properties, DRAFT included, newest first. */
    @GetMapping("/host/properties")
    public ResponseEntity<List<HostPropertyResponse>> myProperties(@AuthenticationPrincipal AuthUser user) {
        return ResponseEntity.ok(hostPropertyService.list(user.id()));
    }
}
