package com.connect.villo.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Getter
@Setter
@Component
@ConfigurationProperties(prefix = "app.supabase")
public class SupabaseProperties {

    /** Project URL, e.g. https://xxxx.supabase.co */
    private String url;

    /** service_role key — server side only, never commit. */
    private String serviceKey;

    /** Public storage bucket name. */
    private String bucket;
}
