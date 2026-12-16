package com.connect.villo.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public record AvailabilityResponse(
        Boolean available,
        LocalDate checkIn,
        LocalDate checkOut,
        Long nights,
        BigDecimal pricePerNight,
        BigDecimal totalAmount
) {}
