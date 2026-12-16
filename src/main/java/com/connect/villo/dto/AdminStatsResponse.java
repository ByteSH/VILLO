package com.connect.villo.dto;

/** Counts for the admin dashboard. */
public record AdminStatsResponse(
        long totalUsers,
        long totalHosts,
        long totalGuests,
        long totalProperties,
        long activeProperties,
        long draftProperties,
        long inactiveProperties,
        long totalBookings,
        long pendingBookings,
        long confirmedBookings,
        long completedBookings,
        long cancelledBookings,
        long totalReviews,
        Double avgRating
) {}
