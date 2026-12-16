package com.connect.villo.controller;

import com.connect.villo.dto.AdminStatsResponse;
import com.connect.villo.dto.HostPropertyResponse;
import com.connect.villo.service.AdminService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Admin-only endpoints. Requires a JWT with ROLE_ADMIN. */
@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class AdminController {

    private final AdminService adminService;

    /** GET /api/admin/stats — counts for the admin dashboard. */
    @GetMapping("/stats")
    public ResponseEntity<AdminStatsResponse> stats() {
        return ResponseEntity.ok(adminService.stats());
    }

    /** PATCH /api/admin/properties/{id}/approve — moderation: set the property ACTIVE. */
    @PatchMapping("/properties/{id}/approve")
    public ResponseEntity<HostPropertyResponse> approve(@PathVariable Long id) {
        return ResponseEntity.ok(adminService.approve(id));
    }
}
