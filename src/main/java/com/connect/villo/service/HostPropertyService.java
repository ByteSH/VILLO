package com.connect.villo.service;

import com.connect.villo.dto.HostPropertyResponse;
import com.connect.villo.dto.PropertyCreateRequest;
import com.connect.villo.entity.Property;
import com.connect.villo.entity.User;
import com.connect.villo.enums.PropertyStatus;
import com.connect.villo.exception.BadRequestException;
import com.connect.villo.exception.ForbiddenException;
import com.connect.villo.exception.ResourceNotFoundException;
import com.connect.villo.repository.PropertyImageRepository;
import com.connect.villo.repository.PropertyRepository;
import com.connect.villo.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Host-side property management (create / update / status / my list).
 * Every write checks that the property belongs to the logged-in host.
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class HostPropertyService {

    private static final String MEDIA_PREFIX = "/media/";

    private final PropertyRepository propertyRepository;
    private final PropertyImageRepository imageRepository;
    private final UserRepository userRepository;

    /** Create a property for the logged-in host. Always starts as DRAFT. */
    @Transactional
    public HostPropertyResponse create(PropertyCreateRequest req, Long hostId) {
        User host = userRepository.findById(hostId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + hostId));

        Property property = Property.builder()
                .host(host)
                .title(req.title().trim())
                .description(req.description())
                .city(req.city().trim())
                .district(req.district().trim())
                .state(req.state().trim())
                .address(req.address().trim())
                .pricePerNight(req.pricePerNight())
                .maxGuests(req.maxGuests())
                .bedrooms(req.bedrooms())
                .bathrooms(req.bathrooms())
                .pool(req.pool())
                .turf(req.turf())
                .status(PropertyStatus.DRAFT)          // client can never set status on create
                .build();

        propertyRepository.save(property);
        return toResponse(property, null);
    }

    /** Full update of editable fields (status is changed only via the status endpoint). */
    @Transactional
    public HostPropertyResponse update(Long id, PropertyCreateRequest req, Long hostId) {
        Property property = findOwned(id, hostId);

        property.setTitle(req.title().trim());
        property.setDescription(req.description());
        property.setCity(req.city().trim());
        property.setDistrict(req.district().trim());
        property.setState(req.state().trim());
        property.setAddress(req.address().trim());
        property.setPricePerNight(req.pricePerNight());
        property.setMaxGuests(req.maxGuests());
        property.setBedrooms(req.bedrooms());
        property.setBathrooms(req.bathrooms());
        property.setPool(req.pool());
        property.setTurf(req.turf());

        propertyRepository.save(property);

        String cover = imageRepository.findFirstByProperty_IdAndCoverTrue(id)
                .map(img -> imageUrl(img.getImageKey()))
                .orElse(null);
        return toResponse(property, cover);
    }

    /** Change status following the allowed transitions. */
    @Transactional
    public HostPropertyResponse updateStatus(Long id, PropertyStatus target, Long hostId) {
        Property property = findOwned(id, hostId);

        if (!isAllowedTransition(property.getStatus(), target)) {
            throw new BadRequestException("Invalid status transition: "
                    + property.getStatus() + " -> " + target);
        }

        property.setStatus(target);
        propertyRepository.save(property);

        String cover = imageRepository.findFirstByProperty_IdAndCoverTrue(id)
                .map(img -> imageUrl(img.getImageKey()))
                .orElse(null);
        return toResponse(property, cover);
    }

    /** All properties of the logged-in host, DRAFT included, newest first. */
    public List<HostPropertyResponse> list(Long hostId) {
        List<Property> properties = propertyRepository.findByHost_IdOrderByCreatedAtDesc(hostId);
        if (properties.isEmpty()) {
            return List.of();
        }

        List<Long> ids = properties.stream().map(Property::getId).toList();
        Map<Long, String> covers = imageRepository.findCovers(ids).stream()
                .collect(Collectors.toMap(
                        PropertyImageRepository.CoverRow::getPropertyId,
                        row -> imageUrl(row.getImageKey())));

        return properties.stream()
                .map(p -> toResponse(p, covers.get(p.getId())))
                .toList();
    }

    // --------------------------------------------------------------- helpers

    private Property findOwned(Long id, Long hostId) {
        Property property = propertyRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Property not found: " + id));

        if (!property.getHost().getId().equals(hostId)) {
            throw new ForbiddenException("You can only manage your own properties");
        }
        return property;
    }

    /**
     * Allowed: DRAFT -> ACTIVE, DRAFT -> INACTIVE, ACTIVE -> INACTIVE, INACTIVE -> ACTIVE.
     * Not allowed: going back to DRAFT, or re-activating something already ACTIVE.
     */
    private boolean isAllowedTransition(PropertyStatus from, PropertyStatus to) {
        if (from == to) {
            return false;
        }
        return switch (from) {
            case DRAFT -> to == PropertyStatus.ACTIVE || to == PropertyStatus.INACTIVE;
            case ACTIVE -> to == PropertyStatus.INACTIVE;
            case INACTIVE -> to == PropertyStatus.ACTIVE;
        };
    }

    private HostPropertyResponse toResponse(Property p, String coverImage) {
        return new HostPropertyResponse(
                p.getId(),
                p.getTitle(),
                p.getDescription(),
                p.getCity(),
                p.getDistrict(),
                p.getState(),
                p.getAddress(),
                p.getPricePerNight(),
                p.getMaxGuests(),
                p.getBedrooms(),
                p.getBathrooms(),
                p.getPool(),
                p.getTurf(),
                p.getStatus(),
                coverImage,
                p.getCreatedAt(),
                p.getUpdatedAt());
    }

    /** Absolute URLs (seeded samples) pass through; storage keys get the media prefix. */
    private String imageUrl(String key) {
        return key.startsWith("http://") || key.startsWith("https://") ? key : MEDIA_PREFIX + key;
    }
}
