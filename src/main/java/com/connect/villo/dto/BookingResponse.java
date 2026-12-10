package com.connect.villo.dto;

import com.connect.villo.enums.BookingStatus;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public record BookingResponse(
        Long id,
        Long propertyId,
        String propertyTitle,
        Long guestId,
        String guestName,
        LocalDate checkIn,
        LocalDate checkOut,
        Integer guests,
        BigDecimal totalAmount,
        BookingStatus status,
        LocalDateTime createdAt
) {}
