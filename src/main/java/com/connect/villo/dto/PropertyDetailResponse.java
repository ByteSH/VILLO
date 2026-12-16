package com.connect.villo.dto;

import com.connect.villo.enums.BookingStatus;
import com.connect.villo.enums.PropertyStatus;

import java.math.BigDecimal;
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
        PropertyStatus status,
        LocalDateTime createdAt,
        LocalDateTime updatedAt,
        HostSummary host,
        List<PropertyImageDto> images,
        Double avgRating,
        Long reviewCount,
        BookingStatus bookingStatus,
        Boolean bookedNow,
        List<ReviewSummary> reviews
) {
    public record HostSummary(Long id, String name, LocalDateTime joinedAt) {}

    public record ReviewSummary(Long id, String guestName, Integer rating, String comment, LocalDateTime createdAt) {}
}
