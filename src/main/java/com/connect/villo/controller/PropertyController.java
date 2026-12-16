package com.connect.villo.controller;

import com.connect.villo.dto.AvailabilityResponse;
import com.connect.villo.dto.PropertyDetailResponse;
import com.connect.villo.dto.PropertyListResponse;
import com.connect.villo.dto.ReviewResponse;
import com.connect.villo.service.PropertyService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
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

    /** GET /api/properties?city= — active properties, optional case-insensitive city filter. */
    @GetMapping
    public ResponseEntity<List<PropertyListResponse>> list(
            @RequestParam(required = false) String city) {
        return ResponseEntity.ok(propertyService.list(city));
    }

    /** GET /api/properties/{id} — full detail. 404 if missing or not ACTIVE. */
    @GetMapping("/{id}")
    public ResponseEntity<PropertyDetailResponse> detail(@PathVariable Long id) {
        return ResponseEntity.ok(propertyService.detail(id));
    }

    /** GET /api/properties/{id}/reviews?page=&size= — paginated reviews, newest first (size max 50). */
    @GetMapping("/{id}/reviews")
    public ResponseEntity<Page<ReviewResponse>> reviews(
            @PathVariable Long id,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        return ResponseEntity.ok(propertyService.reviews(id, page, size));
    }

    /**
     * GET /api/properties/{id}/availability?checkIn=yyyy-MM-dd&checkOut=yyyy-MM-dd
     * Returns whether the dates are free and the total price for the stay.
     */
    @GetMapping("/{id}/availability")
    public ResponseEntity<AvailabilityResponse> availability(
            @PathVariable Long id,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate checkIn,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate checkOut) {
        return ResponseEntity.ok(propertyService.availability(id, checkIn, checkOut));
    }
}
