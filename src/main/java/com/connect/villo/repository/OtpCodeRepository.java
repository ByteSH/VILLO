package com.connect.villo.repository;

import com.connect.villo.entity.OtpCode;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.Optional;

public interface OtpCodeRepository extends JpaRepository<OtpCode, Long> {

    /** Latest OTP for this phone that has not been used yet. */
    Optional<OtpCode> findTopByPhoneAndUsedAtIsNullOrderByCreatedAtDescIdDesc(String phone);

    /** Used for resend cooldown. */
    long countByPhoneAndCreatedAtAfter(String phone, LocalDateTime after);

    /** Daily cap per phone. */
    long countByPhoneAndCreatedAtGreaterThanEqual(String phone, LocalDateTime after);
}
