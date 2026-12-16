package com.connect.villo.storage;

import com.connect.villo.config.SupabaseProperties;
import com.connect.villo.exception.StorageException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

/**
 * Supabase Storage via its REST API (no extra SDK needed).
 * Bucket must be public so publicUrl() works without signing.
 */
@Slf4j
@Service
public class SupabaseStorageService implements StorageService {

    private static final Duration TIMEOUT = Duration.ofSeconds(30);

    private final SupabaseProperties props;
    private final HttpClient http;

    public SupabaseStorageService(SupabaseProperties props) {
        this.props = props;
        this.http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
        if (!isConfigured()) {
            log.warn("Supabase storage is not configured (SUPABASE_URL / SUPABASE_SERVICE_KEY / SUPABASE_BUCKET). "
                    + "Image upload and delete will fail until these env vars are set.");
        }
    }

    private boolean isConfigured() {
        return !isBlank(props.getUrl()) && !isBlank(props.getServiceKey()) && !isBlank(props.getBucket());
    }

    private void requireConfigured() {
        if (!isConfigured()) {
            throw new StorageException("Supabase storage is not configured. Set SUPABASE_URL, SUPABASE_SERVICE_KEY and SUPABASE_BUCKET.");
        }
    }

    @Override
    public String upload(byte[] bytes, String contentType, String key) {
        requireConfigured();
        HttpRequest request = baseRequest(objectUrl(key))
                .header("Content-Type", contentType)
                .header("x-upsert", "false")
                .POST(HttpRequest.BodyPublishers.ofByteArray(bytes))
                .build();

        HttpResponse<String> response = send(request);
        if (response.statusCode() >= 300) {
            throw new StorageException("Storage upload failed (" + response.statusCode() + "): " + response.body());
        }
        return publicUrl(key);
    }

    @Override
    public void delete(String key) {
        requireConfigured();
        HttpRequest request = baseRequest(objectUrl(key)).DELETE().build();
        HttpResponse<String> response = send(request);

        // 404 = already gone, treat as success
        if (response.statusCode() >= 300 && response.statusCode() != 404) {
            throw new StorageException("Storage delete failed (" + response.statusCode() + "): " + response.body());
        }
    }

    @Override
    public String publicUrl(String key) {
        if (key.startsWith("http://") || key.startsWith("https://")) {
            return key;                       // seeded samples / external URLs
        }
        return baseUrl() + "/storage/v1/object/public/" + props.getBucket() + "/" + key;
    }

    // --------------------------------------------------------------- helpers

    private HttpRequest.Builder baseRequest(String url) {
        return HttpRequest.newBuilder(URI.create(url))
                .timeout(TIMEOUT)
                .header("Authorization", "Bearer " + props.getServiceKey())
                .header("apikey", props.getServiceKey());
    }

    private String objectUrl(String key) {
        return baseUrl() + "/storage/v1/object/" + props.getBucket() + "/" + key;
    }

    private String baseUrl() {
        String url = props.getUrl().trim();
        return url.endsWith("/") ? url.substring(0, url.length() - 1) : url;
    }

    private HttpResponse<String> send(HttpRequest request) {
        try {
            return http.send(request, HttpResponse.BodyHandlers.ofString());
        } catch (IOException e) {
            throw new StorageException("Storage service unreachable", e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new StorageException("Storage request interrupted", e);
        }
    }

    private static boolean isBlank(String s) {
        return s == null || s.isBlank();
    }
}
