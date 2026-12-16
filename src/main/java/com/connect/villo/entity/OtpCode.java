package com.connect.villo.entity;

import com.connect.villo.enums.OtpPurpose;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

/**
 * One-time password entry. Table is managed manually (see migrations/otp_codes.sql):
 * id, phone, code_hash, purpose ENUM('LOGIN','REGISTER'), attempts, expires_at, used_at, created_at.
 * The plain OTP is never stored or logged - only its BCrypt hash.
 */
@Entity
@Table(name = "otp_codes")
@Getter @Setter
@AllArgsConstructor @NoArgsConstructor
@Builder
public class OtpCode {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 15)
    private String phone;

    @Column(name = "code_hash", nullable = false)
    private String codeHash;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private OtpPurpose purpose;

    @Column(nullable = false)
    @Builder.Default
    private Integer attempts = 0;

    @Column(name = "expires_at", nullable = false)
    private LocalDateTime expiresAt;

    @Column(name = "used_at")
    private LocalDateTime usedAt;

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;
}
