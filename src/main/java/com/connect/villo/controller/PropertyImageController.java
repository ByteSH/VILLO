package com.connect.villo.controller;

import com.connect.villo.dto.PropertyImageDto;
import com.connect.villo.security.AuthUser;
import com.connect.villo.service.PropertyImageService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

/**
 * Host-only image management for a property.
 * Ownership is always checked against the JWT user, never a client-supplied host id.
 */
@RestController
@RequestMapping("/api/properties/{propertyId}/images")
@RequiredArgsConstructor
@PreAuthorize("hasRole('HOST')")
public class PropertyImageController {

    private final PropertyImageService imageService;

    /** POST /api/properties/{id}/images — multipart field "file" (JPEG/PNG/WEBP, max 5MB). */
    @PostMapping
    public ResponseEntity<PropertyImageDto> upload(@PathVariable Long propertyId,
                                                    @RequestParam("file") MultipartFile file,
                                                    @AuthenticationPrincipal AuthUser user) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(imageService.upload(propertyId, file, user.id()));
    }

    /** DELETE /api/properties/{id}/images/{imageId} — removes row + stored object. */
    @DeleteMapping("/{imageId}")
    public ResponseEntity<Void> delete(@PathVariable Long propertyId,
                                       @PathVariable Long imageId,
                                       @AuthenticationPrincipal AuthUser user) {
        imageService.delete(propertyId, imageId, user.id());
        return ResponseEntity.noContent().build();
    }

    /** PATCH /api/properties/{id}/images/{imageId}/cover — makes this the single cover image. */
    @PatchMapping("/{imageId}/cover")
    public ResponseEntity<PropertyImageDto> setCover(@PathVariable Long propertyId,
                                                     @PathVariable Long imageId,
                                                     @AuthenticationPrincipal AuthUser user) {
        return ResponseEntity.ok(imageService.setCover(propertyId, imageId, user.id()));
    }
}
