package com.connect.villo.service;

import com.connect.villo.repository.BookingRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

/**
 * Daily job: CONFIRMED bookings whose check-out day has passed become COMPLETED,
 * which is what unlocks the review API for the guest.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class BookingCompletionScheduler {

    private final BookingRepository bookingRepository;

    @Scheduled(cron = "${app.booking.complete-cron:0 0 1 * * *}")   // every day at 01:00
    @Transactional
    public void completePastBookings() {
        int updated = bookingRepository.completePastConfirmed(LocalDate.now());
        if (updated > 0) {
            log.info("Auto-completed {} booking(s) past their check-out date", updated);
        }
    }
}
