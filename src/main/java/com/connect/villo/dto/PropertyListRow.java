package com.connect.villo.dto;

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
    String getHostName();
}
