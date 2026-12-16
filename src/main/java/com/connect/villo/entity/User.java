package com.connect.villo.entity;

import com.connect.villo.enums.Role;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(name = "users")
@Getter @Setter
@AllArgsConstructor @NoArgsConstructor
@Builder
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String name;

    /** Optional — authentication is phone + OTP, not email/password. */
    @Column(unique = true, length = 150)
    private String email;

    /** Unused with OTP auth; kept for future password login. */
    @Column
    private String passwordHash;

    /** Login identity: 10-digit Indian mobile, unique + mandatory. */
    @Column(nullable = false, unique = true, length = 15)
    private String phone;

    @Column(nullable = false, length = 20)
    @Enumerated(EnumType.STRING)
    private Role role;

    @CreationTimestamp
    @Column(updatable = false)
    private LocalDateTime createdAt;
}
