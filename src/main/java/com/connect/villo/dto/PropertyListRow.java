package com.connect.villo.dto;

import com.connect.villo.enums.PropertyStatus;

import java.math.BigDecimal;

public interface PropertyListRow {
    Long getId();
    String getTitle();
    String getCity();
    String getDistrict();
    String getState();
    BigDecimal getPricePerNight();
    Integer getMaxGuests();
    Boolean getPool();
    Boolean getTurf();
    PropertyStatus getStatus();
    String getHostName();
    Double getAvgRating();
    Long getReviewCount();
}
