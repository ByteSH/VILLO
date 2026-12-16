package com.connect.villo.service;

import com.connect.villo.dto.PropertyImageDto;
import com.connect.villo.entity.Property;
import com.connect.villo.entity.PropertyImage;
import com.connect.villo.exception.BadRequestException;
import com.connect.villo.exception.ForbiddenException;
import com.connect.villo.exception.ResourceNotFoundException;
import com.connect.villo.exception.StorageException;
import com.connect.villo.repository.PropertyImageRepository;
import com.connect.villo.repository.PropertyRepository;
import com.connect.villo.storage.StorageService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Property image management: upload to object storage, delete, set cover.
 * DB stores only the storage key; the public URL is resolved on read.
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PropertyImageService {

    private static final Set<String> ALLOWED_TYPES = Set.of("image/jpeg", "image/png", "image/webp");
    private static final int MAX_IMAGES_PER_PROPERTY = 10;

    private final PropertyRepository propertyRepository;
    private final PropertyImageRepository imageRepository;
    private final StorageService storageService;

    /** Upload one image: validate -> push to storage -> save row. First image becomes cover. */
    @Transactional
    public PropertyImageDto upload(Long propertyId, MultipartFile file, Long hostId) {
        Property property = findOwned(propertyId, hostId);

        if (file == null || file.isEmpty()) {
            throw new BadRequestException("File is required (multipart field 'file')");
        }
        String contentType = file.getContentType() == null ? "" : file.getContentType().toLowerCase();
        if (!ALLOWED_TYPES.contains(contentType)) {
            throw new BadRequestException("Unsupported file type. Allowed: JPEG, PNG, WEBP");
        }
        if (imageRepository.countByProperty_Id(propertyId) >= MAX_IMAGES_PER_PROPERTY) {
            throw new BadRequestException("Maximum " + MAX_IMAGES_PER_PROPERTY + " images per property");
        }

        byte[] bytes;
        try {
            bytes = file.getBytes();
        } catch (IOException e) {
            throw new StorageException("Could not read uploaded file", e);
        }

        String extension = switch (contentType) {
            case "image/png" -> "png";
            case "image/webp" -> "webp";
            default -> "jpg";
        };
        String key = "properties/" + propertyId + "/" + UUID.randomUUID() + "." + extension;

        storageService.upload(bytes, contentType, key);

        try {
            boolean hasCover = imageRepository.existsByProperty_IdAndCoverTrue(propertyId);
            int nextOrder = (int) imageRepository.countByProperty_Id(propertyId);

            PropertyImage image = PropertyImage.builder()
                    .property(property)
                    .imageKey(key)
                    .sortOrder(nextOrder)
                    .cover(!hasCover)                     // first image automatically becomes cover
                    .build();
            imageRepository.save(image);
            return toDto(image);
        } catch (RuntimeException ex) {
            // DB save failed after the object was uploaded -> remove the orphan from storage
            try {
                storageService.delete(key);
            } catch (RuntimeException cleanupEx) {
                log.warn("Could not roll back uploaded object {}: {}", key, cleanupEx.getMessage());
            }
            throw ex;
        }
    }

    /** Delete an image: row first, then the stored object. If it was the cover, promote the first remaining image. */
    @Transactional
    public void delete(Long propertyId, Long imageId, Long hostId) {
        findOwned(propertyId, hostId);

        PropertyImage image = imageRepository.findByIdAndProperty_Id(imageId, propertyId)
                .orElseThrow(() -> new ResourceNotFoundException("Image not found: " + imageId));

        boolean wasCover = Boolean.TRUE.equals(image.getCover());
        String key = image.getImageKey();

        imageRepository.delete(image);
        imageRepository.flush();

        if (wasCover) {
            List<PropertyImage> remaining = imageRepository.findByProperty_IdOrderBySortOrderAsc(propertyId);
            if (!remaining.isEmpty()) {
                remaining.get(0).setCover(true);
                imageRepository.save(remaining.get(0));
            }
        }

        // external/seeded URLs are not in our storage bucket -> nothing to delete there
        if (!key.startsWith("http://") && !key.startsWith("https://")) {
            try {
                storageService.delete(key);
            } catch (RuntimeException ex) {
                log.warn("Image row {} deleted but storage object {} was not removed: {}", imageId, key, ex.getMessage());
            }
        }
    }

    /** Make this image the only cover of the property. */
    @Transactional
    public PropertyImageDto setCover(Long propertyId, Long imageId, Long hostId) {
        findOwned(propertyId, hostId);

        PropertyImage target = imageRepository.findByIdAndProperty_Id(imageId, propertyId)
                .orElseThrow(() -> new ResourceNotFoundException("Image not found: " + imageId));

        List<PropertyImage> all = imageRepository.findByProperty_IdOrderBySortOrderAsc(propertyId);
        for (PropertyImage img : all) {
            img.setCover(img.getId().equals(imageId));
        }
        imageRepository.saveAll(all);

        return toDto(target);
    }

    // --------------------------------------------------------------- helpers

    private Property findOwned(Long propertyId, Long hostId) {
        Property property = propertyRepository.findById(propertyId)
                .orElseThrow(() -> new ResourceNotFoundException("Property not found: " + propertyId));

        if (!property.getHost().getId().equals(hostId)) {
            throw new ForbiddenException("You can only manage your own properties");
        }
        return property;
    }

    private PropertyImageDto toDto(PropertyImage image) {
        return new PropertyImageDto(
                image.getId(),
                storageService.publicUrl(image.getImageKey()),
                image.getSortOrder(),
                image.getCover());
    }
}
