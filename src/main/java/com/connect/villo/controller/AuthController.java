package com.connect.villo.controller;

import com.connect.villo.dto.AuthRegisterRequest;
import com.connect.villo.dto.AuthResponse;
import com.connect.villo.dto.OtpRequest;
import com.connect.villo.dto.OtpSentResponse;
import com.connect.villo.dto.OtpVerifyRequest;
import com.connect.villo.dto.UserResponse;
import com.connect.villo.security.AuthUser;
import com.connect.villo.service.AuthService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

/**
 * Phone + OTP authentication.
 * register -> sends OTP; login -> sends OTP; login/verify -> checks OTP and returns JWT; me -> current user.
 */
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    /** POST /api/auth/register { name, phone } -> 201, OTP sent (purpose REGISTER); role is always GUEST. */
    @PostMapping("/register")
    public ResponseEntity<OtpSentResponse> register(@Valid @RequestBody AuthRegisterRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(authService.register(req));
    }

    /** POST /api/auth/login { phone } -> 200, OTP sent (purpose LOGIN). */
    @PostMapping("/login")
    public ResponseEntity<OtpSentResponse> login(@Valid @RequestBody OtpRequest req) {
        return ResponseEntity.ok(authService.login(req));
    }

    /** POST /api/auth/login/verify { phone, otp } -> 200 { accessToken, tokenType, expiresInSeconds, user }. */
    @PostMapping("/login/verify")
    public ResponseEntity<AuthResponse> verify(@Valid @RequestBody OtpVerifyRequest req) {
        return ResponseEntity.ok(authService.verify(req));
    }

    /** GET /api/auth/me — requires Authorization: Bearer <token>. */
    @GetMapping("/me")
    public ResponseEntity<UserResponse> me(@AuthenticationPrincipal AuthUser principal) {
        return ResponseEntity.ok(authService.me(principal.id()));
    }
}
