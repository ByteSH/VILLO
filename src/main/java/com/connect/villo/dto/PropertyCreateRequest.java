package com.connect.villo.dto;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;

public record PropertyCreateRequest(
        @NotBlank @Size(max = 150) String title,
        @NotBlank @Size(max = 2000) String description,
        @NotBlank @Size(max = 100) String city,
        @NotBlank @Size(max = 100) String district,
        @NotBlank @Size(max = 100) String state,
        @NotBlank @Size(max = 255) String address,
        @NotNull @DecimalMin("0.0") BigDecimal pricePerNight,
        @NotNull @Min(1) Integer maxGuests,
        @Min(0) Integer bedrooms,
        @Min(0) Integer bathrooms,
        @NotNull Boolean pool,
        @NotNull Boolean turf
) {}
