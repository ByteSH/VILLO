package com.connect.villo.repository;

import com.connect.villo.dto.PropertyListRow;
import com.connect.villo.entity.Property;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

/** Property queries: public list projection, host list and lock-for-booking. */
public interface PropertyRepository extends JpaRepository<Property, Long> {

    /** Public catalogue list; optional case-insensitive city filter. */
    @Query("""
        select p.id            as id,
               p.title         as title,
               p.city          as city,
               p.district      as district,
               p.state         as state,
               p.pricePerNight as pricePerNight,
               p.maxGuests     as maxGuests,
               p.pool          as pool,
               p.turf          as turf
        from Property p
        where (:city is null or lower(p.city) = lower(:city))
        order by p.createdAt desc
        """)
    List<PropertyListRow> findPropertyList(@Param("city") String city);

    /** Host dashboard: every property of a host, newest first. */
    List<Property> findByHost_IdOrderByCreatedAtDesc(Long hostId);

    /** Host browse: all properties with host preloaded, newest first. */
    @Query("select p from Property p join fetch p.host order by p.createdAt desc")
    List<Property> findAllWithHostOrderByCreatedAtDesc();

    /** Host browse: one property with host preloaded. */
    @Query("select p from Property p join fetch p.host where p.id = :id")
    Optional<Property> findByIdWithHost(@Param("id") Long id);

    /**
     * SELECT ... FOR UPDATE on the property row.
     * Serialises concurrent booking attempts on the same property so that the
     * overlap check and the insert happen atomically (no double booking).
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Property p where p.id = :id")
    Optional<Property> findWithLockById(@Param("id") Long id);
}
