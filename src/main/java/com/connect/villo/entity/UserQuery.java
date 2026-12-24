package com.connect.villo.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(name = "user_queries")
@Getter @Setter
@NoArgsConstructor @AllArgsConstructor
@Builder
public class UserQuery {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Phone of the user who raised this query. */
    @Column(nullable = false, length = 15)
    private String phone;

    /** Query type, e.g. CONTACT_SUPPORT. */
    @Column(name = "query_type", nullable = false, length = 50)
    private String queryType;

    @CreationTimestamp
    @Column(updatable = false)
    private LocalDateTime createdAt;
}
