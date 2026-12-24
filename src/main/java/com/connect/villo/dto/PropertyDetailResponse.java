package com.connect.villo.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public record PropertyDetailResponse(
        Long id,
        String title,
        String description,
        String address,
        String city,
        String district,
        String state,
        BigDecimal pricePerNight,
        Integer maxGuests,
        Integer bedrooms,
        Integer bathrooms,
        Boolean pool,
        Boolean turf,
        LocalDateTime createdAt,
        LocalDateTime updatedAt,
        List<PropertyImageDto> images,
        List<LocalDate> bookedDates
) {}
