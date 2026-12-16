package com.connect.villo.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Getter
@Setter
@Component
@ConfigurationProperties(prefix = "app.otp")
public class OtpProperties {

    /** Number of digits in the generated OTP. */
    private int length = 6;

    /** Minutes the OTP stays valid. */
    private int ttlMinutes = 5;

    /** Wrong attempts allowed before the OTP is locked. */
    private int maxAttempts = 3;

    /** Minimum seconds between two OTP requests for the same phone. */
    private int resendCooldownSeconds = 60;

    /** Maximum OTP requests per phone per day. */
    private int maxPerDay = 5;

    /** Dev only: return the OTP in the response body so testing needs no SMS. */
    private boolean exposeInResponse = false;
}
