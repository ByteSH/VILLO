package com.connect.villo.dto;

import com.connect.villo.enums.Role;

import java.time.LocalDateTime;

public record UserResponse(
        Long id,
        String name,
        String phone,
        Role role,
        LocalDateTime createdAt
) {}