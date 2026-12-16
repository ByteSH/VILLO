package com.connect.villo.service;

import com.connect.villo.dto.ReviewCreateRequest;
import com.connect.villo.dto.ReviewResponse;
import com.connect.villo.entity.Booking;
import com.connect.villo.entity.Review;
import com.connect.villo.enums.BookingStatus;
import com.connect.villo.exception.BadRequestException;
import com.connect.villo.exception.ConflictException;
import com.connect.villo.exception.ForbiddenException;
import com.connect.villo.exception.ResourceNotFoundException;
import com.connect.villo.repository.BookingRepository;
import com.connect.villo.repository.ReviewRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Reviews: only the guest of a COMPLETED booking can review it, exactly once.
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ReviewService {

    private final ReviewRepository reviewRepository;
    private final BookingRepository bookingRepository;

    /** Create a review for a completed booking. */
    @Transactional
    public ReviewResponse create(Long bookingId, ReviewCreateRequest req, Long userId) {
        Booking booking = bookingRepository.findByIdWithDetails(bookingId)
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found: " + bookingId));

        if (!booking.getGuest().getId().equals(userId)) {
            throw new ForbiddenException("You can only review your own bookings");
        }
        if (booking.getStatus() != BookingStatus.COMPLETED) {
            throw new BadRequestException("Only COMPLETED bookings can be reviewed");
        }
        if (reviewRepository.existsByBooking_Id(bookingId)) {
            throw new ConflictException("This booking already has a review");
        }

        Review review = Review.builder()
                .booking(booking)
                .property(booking.getProperty())
                .guest(booking.getGuest())
                .rating(req.rating())
                .comment(req.comment())
                .build();
        reviewRepository.save(review);

        return toResponse(review);
    }

    /** Reviews written by the logged-in user, newest first. */
    public List<ReviewResponse> myReviews(Long guestId) {
        return reviewRepository.findByGuestIdWithDetails(guestId).stream()
                .map(this::toResponse)
                .toList();
    }

    private ReviewResponse toResponse(Review r) {
        return new ReviewResponse(
                r.getId(),
                r.getProperty().getId(),
                r.getProperty().getTitle(),
                r.getBooking().getId(),
                r.getGuest().getId(),
                r.getGuest().getName(),
                r.getRating(),
                r.getComment(),
                r.getCreatedAt());
    }
}
