package com.connect.villo.service;

import com.connect.villo.dto.*;
import com.connect.villo.entity.Property;
import com.connect.villo.entity.Review;
import com.connect.villo.enums.BookingStatus;
import com.connect.villo.enums.PropertyStatus;
import com.connect.villo.exception.BadRequestException;
import com.connect.villo.repository.BookingRepository;
import com.connect.villo.repository.PropertyRepository;
import com.connect.villo.repository.ReviewRepository;
import com.connect.villo.util.Ratings;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;

/**
 * Public (read-only) property APIs: list, detail, reviews, availability.
 * Only ACTIVE properties are exposed; DRAFT/INACTIVE behave like 404.
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PropertyService {

    private static final int MAX_REVIEW_PAGE_SIZE = 50;
    private static final int BOOKING_WINDOW_DAYS = 30;

    private final PropertyRepository propertyRepository;
    private final BookingRepository bookingRepository;
    private final ReviewRepository reviewRepository;
    private final PropertyLookup propertyLookup;
    private final PropertyMapper propertyMapper;

    // ------------------------------------------------------------------ list

    /**
     * Active properties, optional case-insensitive city filter.
     * Each property also carries the dates (today .. next 30 days) that are
     * already blocked by PENDING/CONFIRMED bookings.
     */
    public List<PropertyListResponse> list(String city) {
        String cityFilter = (city == null || city.isBlank()) ? null : city.trim();

        List<PropertyListRow> rows = propertyRepository.findPropertyList(PropertyStatus.ACTIVE, cityFilter);
        if (rows.isEmpty()) {
            return List.of();
        }

        List<Long> ids = rows.stream().map(PropertyListRow::getId).toList();
        Map<Long, String> covers = propertyMapper.coverUrls(ids);
        Map<Long, List<LocalDate>> bookedDates = bookedDates(ids);

        return rows.stream()
                .map(row -> new PropertyListResponse(
                        row.getId(),
                        row.getTitle(),
                        row.getCity(),
                        row.getDistrict(),
                        row.getState(),
                        row.getPricePerNight(),
                        row.getMaxGuests(),
                        row.getPool(),
                        row.getTurf(),
                        row.getStatus(),
                        row.getHostName(),
                        covers.get(row.getId()),
                        Ratings.round1(row.getAvgRating()),
                        row.getReviewCount(),
                        bookedDates.getOrDefault(row.getId(), List.of())))
                .toList();
    }

    /**
     * Booked (blocked) nights per property inside [today, today + 30 days).
     * A range is expanded into individual dates; check-out day is not blocked
     * (the guest leaves that morning), matching the overlap rule used by bookings.
     */
    private Map<Long, List<LocalDate>> bookedDates(List<Long> propertyIds) {
        LocalDate today = LocalDate.now();
        LocalDate windowEnd = today.plusDays(BOOKING_WINDOW_DAYS);

        Map<Long, TreeSet<LocalDate>> blocked = new HashMap<>();
        for (BookingRepository.BookedRangeRow range
                : bookingRepository.findBookedRanges(propertyIds, today, windowEnd)) {
            LocalDate start = range.getCheckIn().isBefore(today) ? today : range.getCheckIn();
            LocalDate end = range.getCheckOut().isAfter(windowEnd) ? windowEnd : range.getCheckOut();
            for (LocalDate day = start; day.isBefore(end); day = day.plusDays(1)) {
                blocked.computeIfAbsent(range.getPropertyId(), id -> new TreeSet<>()).add(day);
            }
        }

        Map<Long, List<LocalDate>> result = new HashMap<>();
        blocked.forEach((id, dates) -> result.put(id, new ArrayList<>(dates)));
        return result;
    }

    // ---------------------------------------------------------------- detail

    /**
     * Full detail of one ACTIVE property: host, images, rating and inline reviews,
     * plus the current/upcoming booking status and whether a stay is ongoing today.
     * Rating aggregates are computed from the same review list (no extra query).
     */
    public PropertyDetailResponse detail(Long id) {
        Property property = propertyLookup.active(id);

        List<PropertyImageDto> images = propertyMapper.images(id);
        List<Review> reviews = reviewRepository.findByPropertyIdWithGuest(id);

        // Active = current or upcoming (checkOut >= today), earliest first.
        LocalDate today = LocalDate.now();
        List<BookingRepository.ActiveBookingRow> active = bookingRepository.findActiveBookings(List.of(id), today);

        // nearest active booking's status (null when there is none)
        BookingStatus bookingStatus = active.isEmpty() ? null : active.get(0).getStatus();

        // a CONFIRMED stay happening today: checkIn <= today < checkOut
        boolean bookedNow = active.stream().anyMatch(b ->
                b.getStatus() == BookingStatus.CONFIRMED
                        && !b.getCheckIn().isAfter(today)
                        && b.getCheckOut().isAfter(today));

        Double avgRating = reviews.isEmpty()
                ? null
                : Ratings.round1(reviews.stream().mapToInt(Review::getRating).average().orElse(0));

        return new PropertyDetailResponse(
                property.getId(),
                property.getTitle(),
                property.getDescription(),
                property.getAddress(),
                property.getCity(),
                property.getDistrict(),
                property.getState(),
                property.getPricePerNight(),
                property.getMaxGuests(),
                property.getBedrooms(),
                property.getBathrooms(),
                property.getPool(),
                property.getTurf(),
                property.getStatus(),
                property.getCreatedAt(),
                property.getUpdatedAt(),
                new PropertyDetailResponse.HostSummary(
                        property.getHost().getId(),
                        property.getHost().getName(),
                        property.getHost().getCreatedAt()),
                images,
                avgRating,
                (long) reviews.size(),
                bookingStatus,
                bookedNow,
                reviews.stream()
                        .map(r -> new PropertyDetailResponse.ReviewSummary(
                                r.getId(), r.getGuest().getName(), r.getRating(), r.getComment(), r.getCreatedAt()))
                        .toList());
    }

    // --------------------------------------------------------------- reviews

    /**
     * Paginated reviews of a property, newest first.
     * Page size is clamped to [1, 50] so a client cannot request 10_000 rows.
     */
    public Page<ReviewResponse> reviews(Long propertyId, int page, int size) {
        Property property = propertyLookup.active(propertyId);

        int safeSize = Math.min(Math.max(size, 1), MAX_REVIEW_PAGE_SIZE);
        Pageable pageable = PageRequest.of(Math.max(page, 0), safeSize);

        return reviewRepository.findPageByPropertyId(propertyId, pageable)
                .map(r -> new ReviewResponse(
                        r.getId(),
                        r.getProperty().getId(),
                        property.getTitle(),
                        r.getBooking().getId(),
                        r.getGuest().getId(),
                        r.getGuest().getName(),
                        r.getRating(),
                        r.getComment(),
                        r.getCreatedAt()));
    }

    // ---------------------------------------------------------- availability

    /**
     * Date-overlap check + price quote for a date range.
     * Overlap is counted against PENDING and CONFIRMED bookings only
     * (CANCELLED/COMPLETED do not block dates). Check-out day is free for
     * the next check-in, so ranges are half-open [checkIn, checkOut).
     */
    public AvailabilityResponse availability(Long propertyId, LocalDate checkIn, LocalDate checkOut) {
        // input guards: fail with 400 before touching the database
        if (checkIn == null || checkOut == null) {
            throw new BadRequestException("checkIn and checkOut are required (yyyy-MM-dd)");
        }
        if (!checkOut.isAfter(checkIn)) {
            throw new BadRequestException("checkOut must be after checkIn");
        }
        if (checkIn.isBefore(LocalDate.now())) {
            throw new BadRequestException("checkIn cannot be in the past");
        }

        Property property = propertyLookup.active(propertyId);

        long overlaps = bookingRepository.countOverlapping(propertyId, checkIn, checkOut);
        long nights = ChronoUnit.DAYS.between(checkIn, checkOut);
        // price always comes from the database, never from the client
        BigDecimal total = property.getPricePerNight().multiply(BigDecimal.valueOf(nights));

        return new AvailabilityResponse(
                overlaps == 0,
                checkIn,
                checkOut,
                nights,
                property.getPricePerNight(),
                total);
    }
}
