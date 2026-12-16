package com.connect.villo.dto;

import com.connect.villo.enums.PropertyStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Property representation for host-side APIs (DRAFT included). */
public record HostPropertyResponse(
        Long id,
        String title,
        String description,
        String city,
        String district,
        String state,
        String address,
        BigDecimal pricePerNight,
        Integer maxGuests,
        Integer bedrooms,
        Integer bathrooms,
        Boolean pool,
        Boolean turf,
        PropertyStatus status,
        String coverImage,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {}
