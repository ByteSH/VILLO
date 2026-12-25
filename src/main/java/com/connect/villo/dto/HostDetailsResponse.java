package com.connect.villo.dto;

import java.time.LocalDateTime;

/** Host details shown alongside a property in host-facing browse APIs. */
public record HostDetailsResponse(
        Long id,
        String name,
        String phone,
        LocalDateTime joinedAt
) {}
