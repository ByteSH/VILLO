package com.connect.villo.dto;

import jakarta.validation.constraints.Size;

public record QueryCreateRequest(
        @Size(max = 50) String queryType
) {}
