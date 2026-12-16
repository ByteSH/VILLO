package com.connect.villo.repository;

import com.connect.villo.entity.Booking;
import com.connect.villo.enums.BookingStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;

public interface BookingRepository extends JpaRepository<Booking, Long> {

    interface ActiveBookingRow {
        Long getPropertyId();
        BookingStatus getStatus();
        LocalDate getCheckIn();
        LocalDate getCheckOut();
    }

    /**
     * Current or upcoming bookings only (checkOut today or later), earliest first.
     * Used to show the "current booking status" badge on the property list/detail.
     */
    @Query("""
        select b.property.id as propertyId,
               b.status       as status,
               b.checkIn      as checkIn,
               b.checkOut     as checkOut
        from Booking b
        where b.property.id in :ids
          and b.status in (com.connect.villo.enums.BookingStatus.PENDING,
                           com.connect.villo.enums.BookingStatus.CONFIRMED)
          and b.checkOut >= :today
        order by b.checkIn asc
        """)
    List<ActiveBookingRow> findActiveBookings(@Param("ids") List<Long> ids,
                                              @Param("today") LocalDate today);

    /**
     * Date overlap rule: existing.checkIn < new.checkOut AND existing.checkOut > new.checkIn.
     * Check-out day is free for the next check-in.
     */
    @Query("""
        select count(b) from Booking b
        where b.property.id = :propertyId
          and b.status in (com.connect.villo.enums.BookingStatus.PENDING,
                           com.connect.villo.enums.BookingStatus.CONFIRMED)
          and b.checkIn < :checkOut
          and b.checkOut > :checkIn
        """)
    long countOverlapping(@Param("propertyId") Long propertyId,
                          @Param("checkIn") LocalDate checkIn,
                          @Param("checkOut") LocalDate checkOut);
}
