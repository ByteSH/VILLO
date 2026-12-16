package com.connect.villo.dto;

import java.time.LocalDateTime;

public record ReviewResponse(
        Long id,
        Long propertyId,
        String propertyTitle,
        Long bookingId,
        Long guestId,
        String guestName,
        Integer rating,
        String comment,
        LocalDateTime createdAt
) {}
