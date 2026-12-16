package com.connect.villo.storage;

/**
 * Image storage abstraction. Swappable: Supabase now, S3/R2 later.
 * Keys are storage paths like "properties/12/uuid.jpg".
 */
public interface StorageService {

    /** Uploads bytes and returns the public URL of the stored object. */
    String upload(byte[] bytes, String contentType, String key);

    /** Deletes an object. Missing objects are ignored. */
    void delete(String key);

    /** Resolves a stored key to a browser-usable URL. Absolute URLs pass through unchanged. */
    String publicUrl(String key);
}
