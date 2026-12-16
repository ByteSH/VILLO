package com.connect.villo.service;

import com.connect.villo.dto.PropertyListResponse;
import com.connect.villo.dto.PropertyListRow;
import com.connect.villo.enums.BookingStatus;
import com.connect.villo.enums.PropertyStatus;
import com.connect.villo.repository.BookingRepository;
import com.connect.villo.repository.PropertyImageRepository;
import com.connect.villo.repository.PropertyRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PropertyService {

    private static final String MEDIA_PREFIX = "/media/";

    private final PropertyRepository propertyRepository;
    private final PropertyImageRepository imageRepository;
    private final BookingRepository bookingRepository;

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

    /** Absolute URLs (seeded samples) pass through; storage keys get the media prefix. */
    private String imageUrl(String key) {
        return key.startsWith("http://") || key.startsWith("https://") ? key : MEDIA_PREFIX + key;
    }
}
