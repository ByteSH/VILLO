package com.connect.villo.dto;

public record PropertyImageDto(
        Long id,
        String url,
        Integer sortOrder,
        Boolean cover
) {}
