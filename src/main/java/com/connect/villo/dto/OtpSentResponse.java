package com.connect.villo.dto;

/**
 * Response for OTP request endpoints (register / login).
 * {@code devOtp} is only populated when app.otp.expose-in-response=true (dev only).
 */
public record OtpSentResponse(
        String message,
        int expiresInSeconds,
        String devOtp
) {}
