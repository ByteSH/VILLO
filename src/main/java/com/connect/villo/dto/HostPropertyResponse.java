package com.connect.villo.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Property representation for host-side APIs. */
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
        String coverImage,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {}
