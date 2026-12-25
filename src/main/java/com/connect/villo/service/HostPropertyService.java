package com.connect.villo.service;

import com.connect.villo.dto.HostDetailsResponse;
import com.connect.villo.dto.HostPropertyBrowseDetailResponse;
import com.connect.villo.dto.HostPropertyOverviewResponse;
import com.connect.villo.dto.HostPropertyResponse;
import com.connect.villo.dto.PropertyCreateRequest;
import com.connect.villo.entity.Property;
import com.connect.villo.entity.User;
import com.connect.villo.exception.ResourceNotFoundException;
import com.connect.villo.repository.PropertyRepository;
import com.connect.villo.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

/**
 * Host-side property management (create / update / my list).
 * Every write checks that the property belongs to the logged-in host.
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class HostPropertyService {

    private static final int DETAIL_BOOKED_WINDOW_DAYS = 90;

    private final PropertyRepository propertyRepository;
    private final UserRepository userRepository;
    private final PropertyLookup propertyLookup;
    private final PropertyMapper propertyMapper;
    private final PropertyService propertyService;

    /** Create a property for the logged-in host. */
    @Transactional
    public HostPropertyResponse create(PropertyCreateRequest req, Long hostId) {
        User host = userRepository.findById(hostId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + hostId));

        Property property = Property.builder().host(host).build();
        applyRequest(property, req);

        propertyRepository.save(property);
        return propertyMapper.toHostResponse(property, null);
    }

    /** Full update of editable fields. */
    @Transactional
    public HostPropertyResponse update(Long id, PropertyCreateRequest req, Long hostId) {
        Property property = propertyLookup.owned(id, hostId);
        applyRequest(property, req);
        propertyRepository.save(property);
        return propertyMapper.toHostResponse(property, propertyMapper.coverUrl(id));
    }

    /** All properties of the logged-in host, newest first. */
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

    // ----------------------------------------------------------- host browse

    /** All properties (not only own) with their host details, newest first. */
    public List<HostPropertyOverviewResponse> listAllForHost() {
        List<Property> properties = propertyRepository.findAllWithHostOrderByCreatedAtDesc();
        if (properties.isEmpty()) {
            return List.of();
        }

        List<Long> ids = properties.stream().map(Property::getId).toList();
        Map<Long, String> covers = propertyMapper.coverUrls(ids);

        return properties.stream()
                .map(p -> new HostPropertyOverviewResponse(
                        p.getId(),
                        p.getTitle(),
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
                        covers.get(p.getId()),
                        p.getCreatedAt(),
                        p.getUpdatedAt(),
                        toHostDetails(p.getHost())))
                .toList();
    }

    /** One property (any) with full detail, host details, images and booked dates. */
    public HostPropertyBrowseDetailResponse detailForHost(Long id) {
        Property property = propertyRepository.findByIdWithHost(id)
                .orElseThrow(() -> new ResourceNotFoundException("Property not found: " + id));

        return new HostPropertyBrowseDetailResponse(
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
                toHostDetails(property.getHost()),
                propertyMapper.images(id),
                propertyService.bookedDatesFor(id, DETAIL_BOOKED_WINDOW_DAYS),
                property.getCreatedAt(),
                property.getUpdatedAt());
    }

    // --------------------------------------------------------------- helpers

    private HostDetailsResponse toHostDetails(User host) {
        return new HostDetailsResponse(host.getId(), host.getName(), host.getPhone(), host.getCreatedAt());
    }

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
}
