package com.connect.villo.service;

import com.connect.villo.config.OtpProperties;
import com.connect.villo.dto.OtpSentResponse;
import com.connect.villo.entity.OtpCode;
import com.connect.villo.enums.OtpPurpose;
import com.connect.villo.exception.BadRequestException;
import com.connect.villo.exception.TooManyRequestsException;
import com.connect.villo.repository.OtpCodeRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.LocalDateTime;

/**
 * OTP lifecycle: generate -> hash -> store -> send, then verify with expiry + attempt limits.
 * Plain OTP never touches the database or the logs.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class OtpService {

    private static final SecureRandom RANDOM = new SecureRandom();

    private final OtpCodeRepository otpCodeRepository;
    private final PasswordEncoder passwordEncoder;
    private final SmsSender smsSender;
    private final OtpProperties props;

    /** Generate a new OTP and send it. Enforces resend cooldown and daily cap. */
    @Transactional
    public OtpSentResponse sendOtp(String phone, OtpPurpose purpose) {
        LocalDateTime now = LocalDateTime.now();

        long recent = otpCodeRepository.countByPhoneAndCreatedAtAfter(
                phone, now.minusSeconds(props.getResendCooldownSeconds()));
        if (recent > 0) {
            throw new TooManyRequestsException(
                    "Please wait " + props.getResendCooldownSeconds() + " seconds before requesting another OTP");
        }

        long today = otpCodeRepository.countByPhoneAndCreatedAtGreaterThanEqual(
                phone, now.toLocalDate().atStartOfDay());
        if (today >= props.getMaxPerDay()) {
            throw new TooManyRequestsException("Daily OTP limit reached. Try again tomorrow.");
        }

        String code = generateCode();

        OtpCode otp = OtpCode.builder()
                .phone(phone)
                .codeHash(passwordEncoder.encode(code))       // hash only, never plain
                .purpose(purpose)
                .attempts(0)
                .expiresAt(now.plusMinutes(props.getTtlMinutes()))
                .build();
        otpCodeRepository.save(otp);

        smsSender.sendOtp(phone, code);

        return new OtpSentResponse(
                "OTP sent successfully",
                props.getTtlMinutes() * 60,
                props.isExposeInResponse() ? code : null);    // dev only
    }

    /**
     * Validate an OTP for this phone.
     * BadRequestException is excluded from rollback so that a wrong attempt is
     * persisted (attempts++). Without it, the counter would be rolled back.
     */
    @Transactional(noRollbackFor = BadRequestException.class)
    public void verifyOtp(String phone, String code) {
        OtpCode otp = otpCodeRepository.findTopByPhoneAndUsedAtIsNullOrderByCreatedAtDescIdDesc(phone)
                .orElseThrow(() -> new BadRequestException("No active OTP for this phone. Request a new OTP."));

        LocalDateTime now = LocalDateTime.now();

        if (otp.getExpiresAt().isBefore(now)) {
            throw new BadRequestException("OTP expired. Request a new OTP.");
        }
        if (otp.getAttempts() >= props.getMaxAttempts()) {
            throw new TooManyRequestsException("Too many wrong attempts. Request a new OTP.");
        }
        if (!passwordEncoder.matches(code, otp.getCodeHash())) {
            otp.setAttempts(otp.getAttempts() + 1);
            otpCodeRepository.save(otp);
            throw new BadRequestException("Invalid OTP");
        }

        otp.setUsedAt(now);
        otpCodeRepository.save(otp);
    }

    private String generateCode() {
        StringBuilder sb = new StringBuilder(props.getLength());
        for (int i = 0; i < props.getLength(); i++) {
            sb.append(RANDOM.nextInt(10));
        }
        return sb.toString();
    }
}
