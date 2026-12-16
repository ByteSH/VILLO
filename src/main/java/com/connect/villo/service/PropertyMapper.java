package com.connect.villo.service;

import com.connect.villo.dto.HostPropertyResponse;
import com.connect.villo.dto.PropertyImageDto;
import com.connect.villo.entity.Property;
import com.connect.villo.entity.PropertyImage;
import com.connect.villo.repository.PropertyImageRepository;
import com.connect.villo.storage.StorageService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Single place that turns property/image entities into API responses and
 * resolves stored image keys to public URLs.
 */
@Component
@RequiredArgsConstructor
public class PropertyMapper {

    private final PropertyImageRepository imageRepository;
    private final StorageService storageService;

    /** Host-side view of a property (DRAFT included). */
    public HostPropertyResponse toHostResponse(Property p, String coverImage) {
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

    public PropertyImageDto toImageDto(PropertyImage image) {
        return new PropertyImageDto(
                image.getId(),
                storageService.publicUrl(image.getImageKey()),
                image.getSortOrder(),
                image.getCover());
    }

    /** All images of one property, in display order. */
    public List<PropertyImageDto> images(Long propertyId) {
        return imageRepository.findByProperty_IdOrderBySortOrderAsc(propertyId).stream()
                .map(this::toImageDto)
                .toList();
    }

    /** Cover image URL of one property, or {@code null} when it has none. */
    public String coverUrl(Long propertyId) {
        return imageRepository.findFirstByProperty_IdAndCoverTrue(propertyId)
                .map(image -> storageService.publicUrl(image.getImageKey()))
                .orElse(null);
    }

    /** Cover image URLs for several properties in one query (propertyId -> url). */
    public Map<Long, String> coverUrls(List<Long> propertyIds) {
        if (propertyIds.isEmpty()) {
            return Map.of();
        }
        return imageRepository.findCovers(propertyIds).stream()
                .collect(Collectors.toMap(
                        PropertyImageRepository.CoverRow::getPropertyId,
                        row -> storageService.publicUrl(row.getImageKey())));
    }
}
