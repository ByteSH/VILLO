package com.connect.villo.service;

/**
 * Abstraction over the SMS provider.
 * Dev: LogSmsSender (prints to log). Later: MSG91 / Twilio / SNS implementation.
 */
public interface SmsSender {

    void sendOtp(String phone, String code);
}
