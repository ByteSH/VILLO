package com.connect.villo.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Host browse list item: any property with its host details and cover image. */
public record HostPropertyOverviewResponse(
        Long id,
        String title,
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
        LocalDateTime updatedAt,
        HostDetailsResponse host
) {}
