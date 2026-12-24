package com.connect.villo.controller;

import com.connect.villo.dto.PropertyDetailResponse;
import com.connect.villo.dto.PropertyListResponse;
import com.connect.villo.service.PropertyService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Public property read APIs. No authentication required.
 * Errors are translated to JSON by {@link com.connect.villo.exception.GlobalExceptionHandler}.
 */
@RestController
@RequestMapping("/api/properties")
@RequiredArgsConstructor
public class PropertyController {

    private final PropertyService propertyService;

    /** GET /api/properties?city= — all properties, optional case-insensitive city filter. */
    @GetMapping
    public ResponseEntity<List<PropertyListResponse>> list(
            @RequestParam(required = false) String city) {
        return ResponseEntity.ok(propertyService.list(city));
    }

    /** GET /api/properties/{id} — full detail with booked dates for the next 3 months. */
    @GetMapping("/{id}")
    public ResponseEntity<PropertyDetailResponse> detail(@PathVariable Long id) {
        return ResponseEntity.ok(propertyService.detail(id));
    }
}
