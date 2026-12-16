package com.connect.villo.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/**
 * Development stand-in for a real SMS gateway: writes the OTP to the application log.
 * Never active with the "prod" profile.
 */
@Slf4j
@Component
@Profile("!prod")
public class LogSmsSender implements SmsSender {

    @Override
    public void sendOtp(String phone, String code) {
        log.info("[DEV OTP] phone={} code={}", phone, code);
    }
}
