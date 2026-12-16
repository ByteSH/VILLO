package com.connect.villo.dto;

import com.connect.villo.enums.PropertyStatus;
import jakarta.validation.constraints.NotNull;

public record PropertyStatusUpdateRequest(
        @NotNull PropertyStatus status
) {}
