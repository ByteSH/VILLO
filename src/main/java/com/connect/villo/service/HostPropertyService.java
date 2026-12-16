package com.connect.villo.service;

import com.connect.villo.dto.HostPropertyResponse;
import com.connect.villo.dto.PropertyCreateRequest;
import com.connect.villo.entity.Property;
import com.connect.villo.entity.User;
import com.connect.villo.enums.PropertyStatus;
import com.connect.villo.exception.BadRequestException;
import com.connect.villo.exception.ResourceNotFoundException;
import com.connect.villo.repository.PropertyRepository;
import com.connect.villo.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

/**
 * Host-side property management (create / update / status / my list).
 * Every write checks that the property belongs to the logged-in host.
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class HostPropertyService {

    private final PropertyRepository propertyRepository;
    private final UserRepository userRepository;
    private final PropertyLookup propertyLookup;
    private final PropertyMapper propertyMapper;

    /** Create a property for the logged-in host. Always starts as DRAFT. */
    @Transactional
    public HostPropertyResponse create(PropertyCreateRequest req, Long hostId) {
        User host = userRepository.findById(hostId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + hostId));

        Property property = Property.builder()
                .host(host)
                .status(PropertyStatus.DRAFT)          // client can never set status on create
                .build();
        applyRequest(property, req);

        propertyRepository.save(property);
        return propertyMapper.toHostResponse(property, null);
    }

    /** Full update of editable fields (status is changed only via the status endpoint). */
    @Transactional
    public HostPropertyResponse update(Long id, PropertyCreateRequest req, Long hostId) {
        Property property = propertyLookup.owned(id, hostId);
        applyRequest(property, req);
        propertyRepository.save(property);
        return propertyMapper.toHostResponse(property, propertyMapper.coverUrl(id));
    }

    /** Change status following the allowed transitions. */
    @Transactional
    public HostPropertyResponse updateStatus(Long id, PropertyStatus target, Long hostId) {
        Property property = propertyLookup.owned(id, hostId);

        if (!isAllowedTransition(property.getStatus(), target)) {
            throw new BadRequestException("Invalid status transition: " + property.getStatus() + " -> " + target);
        }

        property.setStatus(target);
        propertyRepository.save(property);
        return propertyMapper.toHostResponse(property, propertyMapper.coverUrl(id));
    }

    /** All properties of the logged-in host, DRAFT included, newest first. */
    public List<HostPropertyResponse> list(Long hostId) {
        List<Property> properties = propertyRepository.findByHost_IdOrderByCreatedAtDesc(hostId);
        if (properties.isEmpty()) {
            return List.of();
        }

        List<Long> ids = properties.stream().map(Property::getId).toList();
        Map<Long, String> covers = propertyMapper.coverUrls(ids);

        return properties.stream()
                .map(p -> propertyMapper.toHostResponse(p, covers.get(p.getId())))
                .toList();
    }

    // --------------------------------------------------------------- helpers

    /** Copies the editable request fields onto the entity (used by both create and update). */
    private void applyRequest(Property property, PropertyCreateRequest req) {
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
}
