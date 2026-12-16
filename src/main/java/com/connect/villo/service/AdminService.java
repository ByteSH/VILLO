package com.connect.villo.service;

import com.connect.villo.dto.AdminStatsResponse;
import com.connect.villo.dto.HostPropertyResponse;
import com.connect.villo.entity.Property;
import com.connect.villo.enums.BookingStatus;
import com.connect.villo.enums.PropertyStatus;
import com.connect.villo.enums.Role;
import com.connect.villo.exception.ResourceNotFoundException;
import com.connect.villo.repository.BookingRepository;
import com.connect.villo.repository.PropertyImageRepository;
import com.connect.villo.repository.PropertyRepository;
import com.connect.villo.repository.ReviewRepository;
import com.connect.villo.repository.UserRepository;
import com.connect.villo.storage.StorageService;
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
    private final PropertyImageRepository imageRepository;
    private final StorageService storageService;

    /** Single aggregate query set for GET /api/admin/stats. */
    public AdminStatsResponse stats() {
        Double avg = reviewRepository.averageRating();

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
                avg == null ? null : Math.round(avg * 10) / 10.0);
    }

    /** Admin approves a property: status becomes ACTIVE (idempotent if already ACTIVE). */
    @Transactional
    public HostPropertyResponse approve(Long propertyId) {
        Property property = propertyRepository.findById(propertyId)
                .orElseThrow(() -> new ResourceNotFoundException("Property not found: " + propertyId));

        if (property.getStatus() != PropertyStatus.ACTIVE) {
            property.setStatus(PropertyStatus.ACTIVE);
            propertyRepository.save(property);
        }

        String cover = imageRepository.findFirstByProperty_IdAndCoverTrue(propertyId)
                .map(img -> storageService.publicUrl(img.getImageKey()))
                .orElse(null);

        return new HostPropertyResponse(
                property.getId(),
                property.getTitle(),
                property.getDescription(),
                property.getCity(),
                property.getDistrict(),
                property.getState(),
                property.getAddress(),
                property.getPricePerNight(),
                property.getMaxGuests(),
                property.getBedrooms(),
                property.getBathrooms(),
                property.getPool(),
                property.getTurf(),
                property.getStatus(),
                cover,
                property.getCreatedAt(),
                property.getUpdatedAt());
    }
}
