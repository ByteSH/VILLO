package com.connect.villo.controller;

import com.connect.villo.dto.PropertyListResponse;
import com.connect.villo.service.PropertyService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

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
}
