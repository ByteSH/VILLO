package com.connect.villo.util;

/** Small numeric helpers used when presenting ratings. */
public final class Ratings {

    private Ratings() {
    }

    /** Rounds an average rating to one decimal place; {@code null} stays {@code null}. */
    public static Double round1(Double value) {
        return value == null ? null : Math.round(value * 10) / 10.0;
    }
}
