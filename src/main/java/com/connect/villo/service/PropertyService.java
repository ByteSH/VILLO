package com.connect.villo.service;

import com.connect.villo.dto.AvailabilityResponse;
import com.connect.villo.dto.PropertyDetailResponse;
import com.connect.villo.dto.PropertyImageDto;
import com.connect.villo.dto.PropertyListResponse;
import com.connect.villo.dto.PropertyListRow;
import com.connect.villo.entity.Property;
import com.connect.villo.exception.BadRequestException;
import com.connect.villo.repository.BookingRepository;
import com.connect.villo.repository.PropertyRepository;
import lombok.RequiredArgsConstructor;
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
 * Public (read-only) property APIs: list, detail and availability.
 * Booked dates are exposed as a flat list of blocked nights.
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PropertyService {

    /** How many days ahead the list shows booked dates. */
    private static final int LIST_BOOKED_WINDOW_DAYS = 30;
    /** How many days ahead the detail page shows booked dates (3 months). */
    private static final int DETAIL_BOOKED_WINDOW_DAYS = 90;

    private final PropertyRepository propertyRepository;
    private final BookingRepository bookingRepository;
    private final PropertyLookup propertyLookup;
    private final PropertyMapper propertyMapper;

    // ------------------------------------------------------------------ list

    /**
     * All properties, optional case-insensitive city filter.
     * Each property carries the dates (today .. next 30 days) that are already
     * blocked by PENDING/CONFIRMED bookings.
     */
    public List<PropertyListResponse> list(String city) {
        String cityFilter = (city == null || city.isBlank()) ? null : city.trim();

        List<PropertyListRow> rows = propertyRepository.findPropertyList(cityFilter);
        if (rows.isEmpty()) {
            return List.of();
        }

        List<Long> ids = rows.stream().map(PropertyListRow::getId).toList();
        Map<Long, String> covers = propertyMapper.coverUrls(ids);
        Map<Long, List<LocalDate>> bookedDates = bookedDates(ids, LIST_BOOKED_WINDOW_DAYS);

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
                        row.getHostName(),
                        covers.get(row.getId()),
                        bookedDates.getOrDefault(row.getId(), List.of())))
                .toList();
    }

    // ---------------------------------------------------------------- detail

    /**
     * Full detail of one property: host, images and booked dates for the next 3 months.
     */
    public PropertyDetailResponse detail(Long id) {
        Property property = propertyLookup.any(id);

        List<PropertyImageDto> images = propertyMapper.images(id);
        Map<Long, List<LocalDate>> booked = bookedDates(List.of(id), DETAIL_BOOKED_WINDOW_DAYS);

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
                property.getCreatedAt(),
                property.getUpdatedAt(),
                new PropertyDetailResponse.HostSummary(
                        property.getHost().getId(),
                        property.getHost().getName(),
                        property.getHost().getCreatedAt()),
                images,
                booked.getOrDefault(id, List.of()));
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

        Property property = propertyLookup.any(propertyId);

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

    // --------------------------------------------------------------- helpers

    /**
     * Booked (blocked) nights per property inside [today, today + days).
     * A range is expanded into individual dates; check-out day is not blocked
     * (the guest leaves that morning), matching the overlap rule used by bookings.
     */
    private Map<Long, List<LocalDate>> bookedDates(List<Long> propertyIds, int days) {
        LocalDate today = LocalDate.now();
        LocalDate windowEnd = today.plusDays(days);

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
}
