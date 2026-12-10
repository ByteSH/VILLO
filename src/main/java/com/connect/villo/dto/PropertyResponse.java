package com.connect.villo.dto;

import com.connect.villo.enums.PropertyStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record PropertyResponse (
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
        Long hostId,
        String hostName,
        String coverImage,
        List<PropertyImageDto> images,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
){}
