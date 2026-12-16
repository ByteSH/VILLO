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

@RestController
@RequestMapping("/api/properties")
@RequiredArgsConstructor
public class PropertyController {

    private final PropertyService propertyService;

    @GetMapping
    public ResponseEntity<List<PropertyListResponse>> list(
            @RequestParam(required = false) String city) {
        return ResponseEntity.ok(propertyService.list(city));
    }

    @GetMapping("/{id}")
    public ResponseEntity<PropertyDetailResponse> detail(@PathVariable Long id) {
        return ResponseEntity.ok(propertyService.detail(id));
    }

    @GetMapping("/{id}/reviews")
    public ResponseEntity<Page<ReviewResponse>> reviews(
            @PathVariable Long id,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        return ResponseEntity.ok(propertyService.reviews(id, page, size));
    }

    @GetMapping("/{id}/availability")
    public ResponseEntity<AvailabilityResponse> availability(
            @PathVariable Long id,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate checkIn,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate checkOut) {
        return ResponseEntity.ok(propertyService.availability(id, checkIn, checkOut));
    }
}
