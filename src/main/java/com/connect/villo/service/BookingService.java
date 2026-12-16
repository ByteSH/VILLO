package com.connect.villo.service;

import com.connect.villo.dto.BookingCreateRequest;
import com.connect.villo.dto.BookingResponse;
import com.connect.villo.entity.Booking;
import com.connect.villo.entity.Property;
import com.connect.villo.entity.User;
import com.connect.villo.enums.BookingStatus;
import com.connect.villo.enums.PropertyStatus;
import com.connect.villo.enums.Role;
import com.connect.villo.exception.BadRequestException;
import com.connect.villo.exception.ConflictException;
import com.connect.villo.exception.ForbiddenException;
import com.connect.villo.exception.ResourceNotFoundException;
import com.connect.villo.repository.BookingRepository;
import com.connect.villo.repository.PropertyRepository;
import com.connect.villo.repository.UserRepository;
import com.connect.villo.security.AuthUser;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;

/**
 * Booking lifecycle: guest creates (overlap checked), guest cancels, host confirms/rejects.
 * Price is always computed server-side from the stored nightly rate.
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class BookingService {

    private final BookingRepository bookingRepository;
    private final PropertyRepository propertyRepository;
    private final UserRepository userRepository;

    /** Create a PENDING booking for the logged-in user. */
    @Transactional
    public BookingResponse create(BookingCreateRequest req, AuthUser user) {
        // Row lock on the property: prevents two concurrent requests booking the same dates.
        Property property = propertyRepository.findWithLockById(req.propertyId())
                .orElseThrow(() -> new ResourceNotFoundException("Property not found: " + req.propertyId()));

        validateBookingRequest(req, property, user);

        if (bookingRepository.countOverlapping(property.getId(), req.checkIn(), req.checkOut()) > 0) {
            throw new ConflictException("Selected dates are not available");
        }

        long nights = ChronoUnit.DAYS.between(req.checkIn(), req.checkOut());
        BigDecimal total = property.getPricePerNight().multiply(BigDecimal.valueOf(nights));

        User guest = userRepository.findById(user.id())
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + user.id()));

        Booking booking = Booking.builder()
                .property(property)
                .guest(guest)
                .checkIn(req.checkIn())
                .checkOut(req.checkOut())
                .guests(req.guests())
                .totalAmount(total)
                .status(BookingStatus.PENDING)
                .build();

        bookingRepository.save(booking);
        return toResponse(booking);
    }

    /** Bookings made by the logged-in guest, newest first. */
    public List<BookingResponse> myBookings(Long guestId) {
        return bookingRepository.findByGuestIdWithDetails(guestId).stream()
                .map(this::toResponse)
                .toList();
    }

    /** Booking detail — visible only to its guest and to the host of the property. */
    public BookingResponse get(Long id, AuthUser user) {
        Booking booking = findWithDetails(id);
        assertCanView(booking, user);
        return toResponse(booking);
    }

    /** Guest cancels own PENDING/CONFIRMED booking before the stay starts. */
    @Transactional
    public BookingResponse cancel(Long id, Long guestId) {
        Booking booking = findWithDetails(id);

        if (!booking.getGuest().getId().equals(guestId)) {
            throw new ForbiddenException("You can only cancel your own bookings");
        }
        if (booking.getStatus() != BookingStatus.PENDING && booking.getStatus() != BookingStatus.CONFIRMED) {
            throw new BadRequestException("Only PENDING or CONFIRMED bookings can be cancelled");
        }
        if (!booking.getCheckIn().isAfter(LocalDate.now())) {
            throw new BadRequestException("Stay has already started; cancellation is not allowed");
        }

        booking.setStatus(BookingStatus.CANCELLED);
        bookingRepository.save(booking);
        return toResponse(booking);
    }

    /** Host side — bookings on all properties owned by this host, newest first. */
    public List<BookingResponse> hostBookings(Long hostId) {
        return bookingRepository.findByHostIdWithDetails(hostId).stream()
                .map(this::toResponse)
                .toList();
    }

    /** Host confirms (CONFIRMED) or rejects (CANCELLED) a PENDING booking on own property. */
    @Transactional
    public BookingResponse hostDecision(Long id, BookingStatus target, Long hostId) {
        if (target != BookingStatus.CONFIRMED && target != BookingStatus.CANCELLED) {
            throw new BadRequestException("Host can only CONFIRMED or CANCELLED (reject) a booking");
        }

        Booking booking = findWithDetails(id);

        if (!booking.getProperty().getHost().getId().equals(hostId)) {
            throw new ForbiddenException("You can only manage bookings for your own properties");
        }
        if (booking.getStatus() != BookingStatus.PENDING) {
            throw new BadRequestException("Only PENDING bookings can be confirmed or rejected");
        }

        booking.setStatus(target);
        bookingRepository.save(booking);
        return toResponse(booking);
    }

    // --------------------------------------------------------------- helpers

    private void validateBookingRequest(BookingCreateRequest req, Property property, AuthUser user) {
        if (property.getStatus() != PropertyStatus.ACTIVE) {
            throw new BadRequestException("Property is not available for booking");
        }
        if (property.getHost().getId().equals(user.id())) {
            throw new BadRequestException("You cannot book your own property");
        }
        if (!req.checkOut().isAfter(req.checkIn())) {
            throw new BadRequestException("checkOut must be after checkIn");
        }
        if (req.checkIn().isBefore(LocalDate.now())) {
            throw new BadRequestException("checkIn cannot be in the past");
        }
        if (req.guests() > property.getMaxGuests()) {
            throw new BadRequestException("Guests exceed maximum capacity (" + property.getMaxGuests() + ")");
        }
    }

    private Booking findWithDetails(Long id) {
        return bookingRepository.findByIdWithDetails(id)
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found: " + id));
    }

    private void assertCanView(Booking booking, AuthUser user) {
        boolean isGuest = booking.getGuest().getId().equals(user.id());
        boolean isHost = booking.getProperty().getHost().getId().equals(user.id());
        boolean isAdmin = user.role() == Role.ADMIN;

        if (!isGuest && !isHost && !isAdmin) {
            throw new ForbiddenException("You do not have access to this booking");
        }
    }

    private BookingResponse toResponse(Booking b) {
        return new BookingResponse(
                b.getId(),
                b.getProperty().getId(),
                b.getProperty().getTitle(),
                b.getGuest().getId(),
                b.getGuest().getName(),
                b.getCheckIn(),
                b.getCheckOut(),
                b.getGuests(),
                b.getTotalAmount(),
                b.getStatus(),
                b.getCreatedAt());
    }
}
