package com.connect.villo.controller;

import com.connect.villo.dto.BookingCreateRequest;
import com.connect.villo.dto.BookingResponse;
import com.connect.villo.dto.BookingStatusUpdateRequest;
import com.connect.villo.security.AuthUser;
import com.connect.villo.service.BookingService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Booking APIs. All require a valid JWT.
 * Guest identity always comes from the token, never from the request body.
 */
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class BookingController {

    private final BookingService bookingService;

    /** POST /api/bookings — any logged-in user books an ACTIVE property; starts as PENDING. */
    @PostMapping("/bookings")
    public ResponseEntity<BookingResponse> create(@Valid @RequestBody BookingCreateRequest req,
                                                   @AuthenticationPrincipal AuthUser user) {
        return ResponseEntity.status(HttpStatus.CREATED).body(bookingService.create(req, user));
    }

    /** GET /api/bookings/my — bookings made by the logged-in user. */
    @GetMapping("/bookings/my")
    public ResponseEntity<List<BookingResponse>> myBookings(@AuthenticationPrincipal AuthUser user) {
        return ResponseEntity.ok(bookingService.myBookings(user.id()));
    }

    /** GET /api/bookings/{id} — guest of the booking or host of the property only. */
    @GetMapping("/bookings/{id}")
    public ResponseEntity<BookingResponse> detail(@PathVariable Long id,
                                                   @AuthenticationPrincipal AuthUser user) {
        return ResponseEntity.ok(bookingService.get(id, user));
    }

    /** PATCH /api/bookings/{id}/cancel — guest cancels own PENDING/CONFIRMED booking. */
    @PatchMapping("/bookings/{id}/cancel")
    public ResponseEntity<BookingResponse> cancel(@PathVariable Long id,
                                                   @AuthenticationPrincipal AuthUser user) {
        return ResponseEntity.ok(bookingService.cancel(id, user.id()));
    }

    /** GET /api/host/bookings — bookings on all properties owned by the logged-in host. */
    @PreAuthorize("hasRole('HOST')")
    @GetMapping("/host/bookings")
    public ResponseEntity<List<BookingResponse>> hostBookings(@AuthenticationPrincipal AuthUser user) {
        return ResponseEntity.ok(bookingService.hostBookings(user.id()));
    }

    /** PATCH /api/host/bookings/{id}/confirm — host confirms (CONFIRMED) or rejects (CANCELLED) a PENDING booking. */
    @PreAuthorize("hasRole('HOST')")
    @PatchMapping("/host/bookings/{id}/confirm")
    public ResponseEntity<BookingResponse> hostDecision(@PathVariable Long id,
                                                         @Valid @RequestBody BookingStatusUpdateRequest req,
                                                         @AuthenticationPrincipal AuthUser user) {
        return ResponseEntity.ok(bookingService.hostDecision(id, req.status(), user.id()));
    }
}
