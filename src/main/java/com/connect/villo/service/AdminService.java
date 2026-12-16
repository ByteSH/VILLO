package com.connect.villo.service;

import com.connect.villo.dto.AdminStatsResponse;
import com.connect.villo.dto.HostPropertyResponse;
import com.connect.villo.entity.Property;
import com.connect.villo.enums.BookingStatus;
import com.connect.villo.enums.PropertyStatus;
import com.connect.villo.enums.Role;
import com.connect.villo.repository.BookingRepository;
import com.connect.villo.repository.PropertyRepository;
import com.connect.villo.repository.ReviewRepository;
import com.connect.villo.repository.UserRepository;
import com.connect.villo.util.Ratings;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Admin dashboard: aggregated counts and property moderation. */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AdminService {

    private final UserRepository userRepository;
    private final PropertyRepository propertyRepository;
    private final BookingRepository bookingRepository;
    private final ReviewRepository reviewRepository;
    private final PropertyLookup propertyLookup;
    private final PropertyMapper propertyMapper;

    /** Counts for GET /api/admin/stats. */
    public AdminStatsResponse stats() {
        return new AdminStatsResponse(
                userRepository.count(),
                userRepository.countByRole(Role.HOST),
                userRepository.countByRole(Role.GUEST),
                propertyRepository.count(),
                propertyRepository.countByStatus(PropertyStatus.ACTIVE),
                propertyRepository.countByStatus(PropertyStatus.DRAFT),
                propertyRepository.countByStatus(PropertyStatus.INACTIVE),
                bookingRepository.count(),
                bookingRepository.countByStatus(BookingStatus.PENDING),
                bookingRepository.countByStatus(BookingStatus.CONFIRMED),
                bookingRepository.countByStatus(BookingStatus.COMPLETED),
                bookingRepository.countByStatus(BookingStatus.CANCELLED),
                reviewRepository.count(),
                Ratings.round1(reviewRepository.averageRating()));
    }

    /** Admin approves a property: status becomes ACTIVE (idempotent when already ACTIVE). */
    @Transactional
    public HostPropertyResponse approve(Long propertyId) {
        Property property = propertyLookup.any(propertyId);

        if (property.getStatus() != PropertyStatus.ACTIVE) {
            property.setStatus(PropertyStatus.ACTIVE);
            propertyRepository.save(property);
        }

        return propertyMapper.toHostResponse(property, propertyMapper.coverUrl(propertyId));
    }
}
