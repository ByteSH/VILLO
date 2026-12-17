package com.connect.villo.dto;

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
        String hostName,
        String coverImage,
        List<LocalDate> bookedDates
) {}
