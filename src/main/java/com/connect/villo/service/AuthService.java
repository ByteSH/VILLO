package com.connect.villo.service;

import com.connect.villo.dto.*;
import com.connect.villo.entity.User;
import com.connect.villo.enums.OtpPurpose;
import com.connect.villo.enums.Role;
import com.connect.villo.exception.BadRequestException;
import com.connect.villo.exception.ConflictException;
import com.connect.villo.exception.ResourceNotFoundException;
import com.connect.villo.repository.UserRepository;
import com.connect.villo.security.JwtService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Phone + OTP authentication flows. */
@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final OtpService otpService;
    private final JwtService jwtService;

    /**
     * Register a guest/host and send a REGISTER OTP.
     * If OTP sending fails (e.g. cooldown), the user insert is rolled back too.
     */
    @Transactional
    public OtpSentResponse register(AuthRegisterRequest req) {
        if (req.role() == Role.ADMIN) {
            throw new BadRequestException("ADMIN role cannot be self-registered");
        }
        if (userRepository.existsByPhone(req.phone())) {
            throw new ConflictException("Phone already registered. Please login instead.");
        }

        User user = User.builder()
                .name(req.name().trim())
                .phone(req.phone())
                .role(req.role())
                .build();
        userRepository.save(user);

        return otpService.sendOtp(req.phone(), OtpPurpose.REGISTER);
    }

    /** Existing user requests a LOGIN OTP. */
    public OtpSentResponse login(OtpRequest req) {
        if (!userRepository.existsByPhone(req.phone())) {
            throw new ResourceNotFoundException("No account found for this phone. Please register first.");
        }
        return otpService.sendOtp(req.phone(), OtpPurpose.LOGIN);
    }

    /** Verify OTP and issue a JWT. This is the actual "login". */
    public AuthResponse verify(OtpVerifyRequest req) {
        otpService.verifyOtp(req.phone(), req.otp());

        User user = userRepository.findByPhone(req.phone())
                .orElseThrow(() -> new ResourceNotFoundException("No account found for this phone"));

        String token = jwtService.generate(user);
        return new AuthResponse(token, "Bearer", jwtService.getExpirySeconds(), toResponse(user));
    }

    @Transactional(readOnly = true)
    public UserResponse me(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + userId));
        return toResponse(user);
    }

    private UserResponse toResponse(User u) {
        return new UserResponse(u.getId(), u.getName(), u.getEmail(), u.getPhone(), u.getRole(), u.getCreatedAt());
    }
}
