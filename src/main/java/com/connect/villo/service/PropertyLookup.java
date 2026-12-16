package com.connect.villo.service;

import com.connect.villo.entity.Property;
import com.connect.villo.enums.PropertyStatus;
import com.connect.villo.exception.ForbiddenException;
import com.connect.villo.exception.ResourceNotFoundException;
import com.connect.villo.repository.PropertyRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Shared property lookups with the access rules used across services.
 * Keeps "not found" and "not yours" behaviour in one place.
 */
@Component
@RequiredArgsConstructor
public class PropertyLookup {

    private final PropertyRepository propertyRepository;

    /** Any property by id (any status), or 404. */
    public Property any(Long id) {
        return propertyRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Property not found: " + id));
    }

    /** Public view: only ACTIVE properties are visible; DRAFT/INACTIVE look like 404. */
    public Property active(Long id) {
        return propertyRepository.findById(id)
                .filter(p -> p.getStatus() == PropertyStatus.ACTIVE)
                .orElseThrow(() -> new ResourceNotFoundException("Property not found: " + id));
    }

    /** Host management: property must exist and belong to hostId, else 404 / 403. */
    public Property owned(Long id, Long hostId) {
        Property property = any(id);
        if (!property.getHost().getId().equals(hostId)) {
            throw new ForbiddenException("You can only manage your own properties");
        }
        return property;
    }
}
