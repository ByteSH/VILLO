package com.connect.villo.dto;

import com.connect.villo.enums.BookingStatus;
import com.connect.villo.enums.PropertyStatus;

import java.math.BigDecimal;

public record PropertyListResponse(
        Long id,
        String title,
        String city,
        String district,
        String state,
        BigDecimal pricePerNight,
        Integer maxGuests,
        PropertyStatus status,
        String hostName,
        String coverImage,
        Double avgRating,
        Long reviewCount,
        BookingStatus bookingStatus
) {}
