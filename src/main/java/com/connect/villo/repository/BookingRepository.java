package com.connect.villo.repository;

import com.connect.villo.entity.Booking;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface BookingRepository extends JpaRepository<Booking, Long> {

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
