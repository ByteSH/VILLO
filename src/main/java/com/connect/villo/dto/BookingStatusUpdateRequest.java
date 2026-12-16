package com.connect.villo.dto;

import com.connect.villo.enums.BookingStatus;
import jakarta.validation.constraints.NotNull;

/** Host decision on a PENDING booking: CONFIRMED or CANCELLED (reject). */
public record BookingStatusUpdateRequest(
        @NotNull BookingStatus status
) {}
