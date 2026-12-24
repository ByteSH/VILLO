package com.connect.villo.controller;

import com.connect.villo.dto.QueryCreateRequest;
import com.connect.villo.dto.QueryResponse;
import com.connect.villo.security.AuthUser;
import com.connect.villo.service.QueryService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

/**
 * Query button API. Requires a valid Bearer token; phone comes from JWT.
 * Body is optional — defaults to CONTACT_SUPPORT.
 */
@RestController
@RequestMapping("/api/queries")
@RequiredArgsConstructor
public class QueryController {

    private final QueryService queryService;

    /** POST /api/queries { queryType? } -> 201, saved query. */
    @PostMapping
    public ResponseEntity<QueryResponse> create(
            @AuthenticationPrincipal AuthUser principal,
            @Valid @RequestBody(required = false) QueryCreateRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(queryService.create(principal, req));
    }
}
