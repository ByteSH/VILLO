package com.connect.villo.dto;

import java.time.LocalDateTime;

public record QueryResponse(
        Long id,
        String phone,
        String queryType,
        LocalDateTime createdAt
) {}
