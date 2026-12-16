package com.connect.villo.service;

import com.connect.villo.dto.PropertyImageDto;
import com.connect.villo.entity.Property;
import com.connect.villo.entity.PropertyImage;
import com.connect.villo.exception.BadRequestException;
import com.connect.villo.exception.ResourceNotFoundException;
import com.connect.villo.exception.StorageException;
import com.connect.villo.repository.PropertyImageRepository;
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
 * Host-side property images: upload to object storage, delete, set cover.
 * The database stores only the storage key; the public URL is resolved on read.
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PropertyImageService {

    private static final Set<String> ALLOWED_TYPES = Set.of("image/jpeg", "image/png", "image/webp");
    private static final int MAX_IMAGES_PER_PROPERTY = 10;

    private final PropertyImageRepository imageRepository;
    private final PropertyLookup propertyLookup;
    private final PropertyMapper propertyMapper;
    private final StorageService storageService;

    /** Upload one image: validate -> push to storage -> save row. First image becomes cover. */
    @Transactional
    public PropertyImageDto upload(Long propertyId, MultipartFile file, Long hostId) {
        Property property = propertyLookup.owned(propertyId, hostId);
        validateFile(file);
        if (imageRepository.countByProperty_Id(propertyId) >= MAX_IMAGES_PER_PROPERTY) {
            throw new BadRequestException("Maximum " + MAX_IMAGES_PER_PROPERTY + " images per property");
        }

        String contentType = file.getContentType().toLowerCase();
        String key = buildKey(propertyId, contentType);

        storageService.upload(readBytes(file), contentType, key);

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
            return propertyMapper.toImageDto(image);
        } catch (RuntimeException ex) {
            // DB save failed after upload -> remove the orphan object from storage
            try {
                storageService.delete(key);
            } catch (RuntimeException cleanupEx) {
                log.warn("Could not roll back uploaded object {}: {}", key, cleanupEx.getMessage());
            }
            throw ex;
        }
    }

    /** Delete an image (row first, then stored object). If it was the cover, promote the first remaining image. */
    @Transactional
    public void delete(Long propertyId, Long imageId, Long hostId) {
        propertyLookup.owned(propertyId, hostId);

        PropertyImage image = findImage(propertyId, imageId);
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

        deleteFromStorageQuietly(imageId, key);
    }

    /** Make this image the only cover of the property. */
    @Transactional
    public PropertyImageDto setCover(Long propertyId, Long imageId, Long hostId) {
        propertyLookup.owned(propertyId, hostId);

        PropertyImage target = findImage(propertyId, imageId);

        List<PropertyImage> all = imageRepository.findByProperty_IdOrderBySortOrderAsc(propertyId);
        for (PropertyImage img : all) {
            img.setCover(img.getId().equals(imageId));
        }
        imageRepository.saveAll(all);

        return propertyMapper.toImageDto(target);
    }

    // --------------------------------------------------------------- helpers

    private void validateFile(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BadRequestException("File is required (multipart field 'file')");
        }
        String contentType = file.getContentType() == null ? "" : file.getContentType().toLowerCase();
        if (!ALLOWED_TYPES.contains(contentType)) {
            throw new BadRequestException("Unsupported file type. Allowed: JPEG, PNG, WEBP");
        }
    }

    private PropertyImage findImage(Long propertyId, Long imageId) {
        return imageRepository.findByIdAndProperty_Id(imageId, propertyId)
                .orElseThrow(() -> new ResourceNotFoundException("Image not found: " + imageId));
    }

    private byte[] readBytes(MultipartFile file) {
        try {
            return file.getBytes();
        } catch (IOException e) {
            throw new StorageException("Could not read uploaded file", e);
        }
    }

    /** Storage path: properties/{propertyId}/{uuid}.{ext} */
    private String buildKey(Long propertyId, String contentType) {
        String extension = switch (contentType) {
            case "image/png" -> "png";
            case "image/webp" -> "webp";
            default -> "jpg";
        };
        return "properties/" + propertyId + "/" + UUID.randomUUID() + "." + extension;
    }

    /** Seeded/external URLs are not in our bucket, so only delete our own keys; failures are logged, not fatal. */
    private void deleteFromStorageQuietly(Long imageId, String key) {
        if (key.startsWith("http://") || key.startsWith("https://")) {
            return;
        }
        try {
            storageService.delete(key);
        } catch (RuntimeException ex) {
            log.warn("Image row {} deleted but storage object {} was not removed: {}", imageId, key, ex.getMessage());
        }
    }
}
