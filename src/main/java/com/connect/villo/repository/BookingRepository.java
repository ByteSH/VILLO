package com.connect.villo.repository;

import com.connect.villo.entity.Booking;
import com.connect.villo.enums.BookingStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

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

    /** "My bookings" — guest side, property + guest joined in one query. */
    @Query("""
        select b from Booking b
        join fetch b.property
        join fetch b.guest
        where b.guest.id = :guestId
        order by b.createdAt desc
        """)
    List<Booking> findByGuestIdWithDetails(@Param("guestId") Long guestId);

    /** Host side — bookings on all properties owned by this host. */
    @Query("""
        select b from Booking b
        join fetch b.property
        join fetch b.guest
        where b.property.host.id = :hostId
        order by b.createdAt desc
        """)
    List<Booking> findByHostIdWithDetails(@Param("hostId") Long hostId);

    /** Single booking with property + guest preloaded (for detail / access checks). */
    @Query("""
        select b from Booking b
        join fetch b.property
        join fetch b.guest
        where b.id = :id
        """)
    Optional<Booking> findByIdWithDetails(@Param("id") Long id);

    /** A booked date range (used to build the per-property booked-dates list). */
    interface BookedRangeRow {
        Long getPropertyId();
        LocalDate getCheckIn();
        LocalDate getCheckOut();
    }

    /**
     * Bookings that block dates inside the window [today, windowEnd) for these properties.
     * Only PENDING and CONFIRMED bookings block dates.
     */
    @Query("""
        select b.property.id as propertyId, b.checkIn as checkIn, b.checkOut as checkOut
        from Booking b
        where b.property.id in :ids
          and b.status in (com.connect.villo.enums.BookingStatus.PENDING,
                           com.connect.villo.enums.BookingStatus.CONFIRMED)
          and b.checkIn < :windowEnd
          and b.checkOut > :today
        """)
    List<BookedRangeRow> findBookedRanges(@Param("ids") List<Long> ids,
                                          @Param("today") LocalDate today,
                                          @Param("windowEnd") LocalDate windowEnd);

    /** Admin stats. */
    long countByStatus(BookingStatus status);

    /**
     * Auto-completion: CONFIRMED bookings whose check-out day has arrived become COMPLETED.
     * Run by {@code BookingCompletionScheduler} once a day.
     */
    @Modifying
    @Query("""
        update Booking b
        set b.status = com.connect.villo.enums.BookingStatus.COMPLETED
        where b.status = com.connect.villo.enums.BookingStatus.CONFIRMED
          and b.checkOut <= :today
        """)
    int completePastConfirmed(@Param("today") LocalDate today);
}
