package com.connect.villo.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Getter
@Setter
@Component
@ConfigurationProperties(prefix = "app.jwt")
public class JwtProperties {

    /** HS256 secret - must be at least 32 bytes. Override with JWT_SECRET env var in prod. */
    private String secret;

    /** Token lifetime in minutes. */
    private long expiryMinutes = 1440;
}
