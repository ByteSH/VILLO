package com.connect.villo.service;

import com.connect.villo.dto.*;
import com.connect.villo.entity.Property;
import com.connect.villo.entity.PropertyImage;
import com.connect.villo.entity.Review;
import com.connect.villo.enums.BookingStatus;
import com.connect.villo.enums.PropertyStatus;
import com.connect.villo.exception.BadRequestException;
import com.connect.villo.exception.ResourceNotFoundException;
import com.connect.villo.repository.BookingRepository;
import com.connect.villo.repository.PropertyImageRepository;
import com.connect.villo.repository.PropertyRepository;
import com.connect.villo.repository.ReviewRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Read-side business logic for properties.
 * Read-only transaction by default; only ACTIVE properties are exposed publicly.
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PropertyService {

    private static final String MEDIA_PREFIX = "/media/";
    private static final int MAX_REVIEW_PAGE_SIZE = 50;

    private final PropertyRepository propertyRepository;
    private final PropertyImageRepository imageRepository;
    private final BookingRepository bookingRepository;
    private final ReviewRepository reviewRepository;

    // ------------------------------------------------------------------ list

    public List<PropertyListResponse> list(String city) {
        String cityFilter = (city == null || city.isBlank()) ? null : city.trim();

        List<PropertyListRow> rows = propertyRepository.findPropertyList(PropertyStatus.ACTIVE, cityFilter);
        if (rows.isEmpty()) {
            return List.of();
        }

        List<Long> ids = rows.stream().map(PropertyListRow::getId).toList();

        Map<Long, String> covers = imageRepository.findCovers(ids).stream()
                .collect(Collectors.toMap(
                        PropertyImageRepository.CoverRow::getPropertyId,
                        row -> imageUrl(row.getImageKey())));

        // earliest current/upcoming booking per property wins (query is ordered by checkIn)
        Map<Long, BookingStatus> bookingStatuses = bookingRepository
                .findActiveBookings(ids, LocalDate.now()).stream()
                .collect(Collectors.toMap(
                        BookingRepository.ActiveBookingRow::getPropertyId,
                        BookingRepository.ActiveBookingRow::getStatus,
                        (first, second) -> first));

        return rows.stream()
                .map(row -> new PropertyListResponse(
                        row.getId(),
                        row.getTitle(),
                        row.getCity(),
                        row.getDistrict(),
                        row.getState(),
                        row.getPricePerNight(),
                        row.getMaxGuests(),
                        row.getStatus(),
                        row.getHostName(),
                        covers.get(row.getId()),
                        row.getAvgRating() == null ? null : Math.round(row.getAvgRating() * 10) / 10.0,
                        row.getReviewCount(),
                        bookingStatuses.get(row.getId())))
                .toList();
    }

    // ---------------------------------------------------------------- detail

    /**
     * Full property detail for the public detail page.
     * Only ACTIVE properties are visible; DRAFT/INACTIVE throw 404.
     * Aggregates (avgRating, reviewCount) are computed in Java from the same
     * review list that is returned inline, so no extra query is needed.
     */
    public PropertyDetailResponse detail(Long id) {
        Property property = findActiveProperty(id);

        List<PropertyImageDto> images = imageRepository.findByProperty_IdOrderBySortOrderAsc(id).stream()
                .map(i -> new PropertyImageDto(i.getId(), imageUrl(i.getImageKey()), i.getSortOrder(), i.getCover()))
                .toList();

        List<Review> reviews = reviewRepository.findByPropertyIdWithGuest(id);
        double avg = reviews.stream().mapToInt(Review::getRating).average().orElse(0);

        // Active = current or upcoming (checkOut >= today), earliest first.
        LocalDate today = LocalDate.now();
        List<BookingRepository.ActiveBookingRow> active = bookingRepository.findActiveBookings(List.of(id), today);

        // bookingStatus: nearest active booking's status (null when there is none).
        BookingStatus bookingStatus = active.isEmpty() ? null : active.get(0).getStatus();

        // bookedNow: is a CONFIRMED stay happening today? (checkIn <= today < checkOut)
        boolean bookedNow = active.stream().anyMatch(b ->
                b.getStatus() == BookingStatus.CONFIRMED
                        && !b.getCheckIn().isAfter(today)
                        && b.getCheckOut().isAfter(today));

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
                reviews.isEmpty() ? null : Math.round(avg * 10) / 10.0,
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
     * Paginated reviews for a property, newest first.
     * Page size is clamped to [1, 50] so a client cannot request 10_000 rows.
     */
    public Page<ReviewResponse> reviews(Long propertyId, int page, int size) {
        findActiveProperty(propertyId);

        int safeSize = Math.min(Math.max(size, 1), MAX_REVIEW_PAGE_SIZE);
        Pageable pageable = PageRequest.of(Math.max(page, 0), safeSize);

        return reviewRepository.findPageByPropertyId(propertyId, pageable)
                .map(r -> new ReviewResponse(
                        r.getId(),
                        r.getProperty().getId(),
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
        // --- input guards: fail with 400 before touching the database
        if (checkIn == null || checkOut == null) {
            throw new BadRequestException("checkIn and checkOut are required (yyyy-MM-dd)");
        }
        if (!checkOut.isAfter(checkIn)) {
            throw new BadRequestException("checkOut must be after checkIn");
        }
        if (checkIn.isBefore(LocalDate.now())) {
            throw new BadRequestException("checkIn cannot be in the past");
        }

        // 404 when the property does not exist or is not ACTIVE
        Property property = findActiveProperty(propertyId);

        long overlaps = bookingRepository.countOverlapping(propertyId, checkIn, checkOut);
        long nights = ChronoUnit.DAYS.between(checkIn, checkOut);
        // price is taken from the DB, never trusted from the client
        BigDecimal total = property.getPricePerNight().multiply(BigDecimal.valueOf(nights));

        return new AvailabilityResponse(
                overlaps == 0,
                checkIn,
                checkOut,
                nights,
                property.getPricePerNight(),
                total);
    }

    // --------------------------------------------------------------- helpers

    private Property findActiveProperty(Long id) {
        return propertyRepository.findById(id)
                .filter(p -> p.getStatus() == PropertyStatus.ACTIVE)
                .orElseThrow(() -> new ResourceNotFoundException("Property not found: " + id));
    }

    /** Absolute URLs (seeded samples) pass through; storage keys get the media prefix. */
    private String imageUrl(String key) {
        return key.startsWith("http://") || key.startsWith("https://") ? key : MEDIA_PREFIX + key;
    }
}
