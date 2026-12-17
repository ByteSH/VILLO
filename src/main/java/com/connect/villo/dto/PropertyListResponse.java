package com.connect.villo.dto;

import com.connect.villo.enums.PropertyStatus;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record PropertyListResponse(
        Long id,
        String title,
        String city,
        String district,
        String state,
        BigDecimal pricePerNight,
        Integer maxGuests,
        Boolean pool,
        Boolean turf,
        PropertyStatus status,
        String hostName,
        String coverImage,
        Double avgRating,
        Long reviewCount,
        List<LocalDate> bookedDates
) {}
