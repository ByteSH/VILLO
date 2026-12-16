package com.connect.villo.controller;

import com.connect.villo.dto.ReviewCreateRequest;
import com.connect.villo.dto.ReviewResponse;
import com.connect.villo.security.AuthUser;
import com.connect.villo.service.ReviewService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** Review APIs — require a valid JWT; identity comes from the token. */
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class ReviewController {

    private final ReviewService reviewService;

    /** POST /api/bookings/{id}/review — guest reviews own COMPLETED booking, once. */
    @PostMapping("/bookings/{id}/review")
    public ResponseEntity<ReviewResponse> create(@PathVariable Long id,
                                                  @Valid @RequestBody ReviewCreateRequest req,
                                                  @AuthenticationPrincipal AuthUser user) {
        return ResponseEntity.status(HttpStatus.CREATED).body(reviewService.create(id, req, user.id()));
    }

    /** GET /api/reviews/my — reviews written by the logged-in user. */
    @GetMapping("/reviews/my")
    public ResponseEntity<List<ReviewResponse>> myReviews(@AuthenticationPrincipal AuthUser user) {
        return ResponseEntity.ok(reviewService.myReviews(user.id()));
    }
}
