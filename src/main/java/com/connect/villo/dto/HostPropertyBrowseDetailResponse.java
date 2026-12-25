package com.connect.villo.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/** Host browse detail: full property info with host details, images and booked dates. */
public record HostPropertyBrowseDetailResponse(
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
        HostDetailsResponse host,
        List<PropertyImageDto> images,
        List<LocalDate> bookedDates,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {}
