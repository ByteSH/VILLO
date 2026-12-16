package com.connect.villo.repository;

import com.connect.villo.entity.Review;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ReviewRepository extends JpaRepository<Review, Long> {

    /** All reviews of a property, newest first — guest joined in the same query (no N+1). */
    @Query("""
        select r from Review r
        join fetch r.guest
        where r.property.id = :propertyId
        order by r.createdAt desc
        """)
    List<Review> findByPropertyIdWithGuest(@Param("propertyId") Long propertyId);

    /** Paginated reviews for GET /api/properties/{id}/reviews */
    @Query(value = """
        select r from Review r
        join fetch r.guest
        where r.property.id = :propertyId
        order by r.createdAt desc
        """,
        countQuery = "select count(r) from Review r where r.property.id = :propertyId")
    Page<Review> findPageByPropertyId(@Param("propertyId") Long propertyId, Pageable pageable);

    /** Reviews written by one guest, newest first (property + guest joined). */
    @Query("""
        select r from Review r
        join fetch r.property
        join fetch r.guest
        where r.guest.id = :guestId
        order by r.createdAt desc
        """)
    List<Review> findByGuestIdWithDetails(@Param("guestId") Long guestId);

    boolean existsByBooking_Id(Long bookingId);

    @Query("select avg(r.rating) from Review r")
    Double averageRating();
}
