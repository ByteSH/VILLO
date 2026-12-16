package com.connect.villo.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record OtpVerifyRequest(
        @NotBlank @Pattern(regexp = "^[6-9]\\d{9}$", message = "must be a 10-digit Indian mobile number") String phone,
        @NotBlank @Pattern(regexp = "^\\d{6}$", message = "must be a 6-digit OTP") String otp
) {}
