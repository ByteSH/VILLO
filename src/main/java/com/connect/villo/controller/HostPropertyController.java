package com.connect.villo.controller;

import com.connect.villo.dto.HostPropertyBrowseDetailResponse;
import com.connect.villo.dto.HostPropertyOverviewResponse;
import com.connect.villo.dto.HostPropertyResponse;
import com.connect.villo.dto.PropertyCreateRequest;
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

    /** POST /api/properties — create a property. */
    @PostMapping("/properties")
    public ResponseEntity<HostPropertyResponse> create(@Valid @RequestBody PropertyCreateRequest req,
                                                        @AuthenticationPrincipal AuthUser user) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(hostPropertyService.create(req, user.id()));
    }

    /** PUT /api/properties/{id} — update own property. */
    @PutMapping("/properties/{id}")
    public ResponseEntity<HostPropertyResponse> update(@PathVariable Long id,
                                                        @Valid @RequestBody PropertyCreateRequest req,
                                                        @AuthenticationPrincipal AuthUser user) {
        return ResponseEntity.ok(hostPropertyService.update(id, req, user.id()));
    }

    /** GET /api/host/properties — all own properties, newest first. */
    @GetMapping("/host/properties")
    public ResponseEntity<List<HostPropertyResponse>> myProperties(@AuthenticationPrincipal AuthUser user) {
        return ResponseEntity.ok(hostPropertyService.list(user.id()));
    }

    /** GET /api/host/properties-all — all properties with host details, newest first. */
    @GetMapping("/host/properties-all")
    public ResponseEntity<List<HostPropertyOverviewResponse>> allProperties() {
        return ResponseEntity.ok(hostPropertyService.listAllForHost());
    }

    /** GET /api/host/properties-all/{id} — one property with host details, images and booked dates. */
    @GetMapping("/host/properties-all/{id}")
    public ResponseEntity<HostPropertyBrowseDetailResponse> propertyDetail(@PathVariable Long id) {
        return ResponseEntity.ok(hostPropertyService.detailForHost(id));
    }
}
