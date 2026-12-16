package com.connect.villo.repository;

import com.connect.villo.dto.PropertyListRow;
import com.connect.villo.entity.Property;
import com.connect.villo.enums.PropertyStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface PropertyRepository extends JpaRepository<Property, Long> {

    @Query("""
        select p.id            as id,
               p.title         as title,
               p.city          as city,
               p.district      as district,
               p.state         as state,
               p.pricePerNight as pricePerNight,
               p.maxGuests     as maxGuests,
               p.status        as status,
               p.host.name     as hostName,
               (select avg(r.rating) from Review r where r.property = p) as avgRating,
               (select count(r) from Review r where r.property = p)      as reviewCount
        from Property p
        where p.status = :status
          and (:city is null or lower(p.city) = lower(:city))
        order by p.createdAt desc
        """)
    List<PropertyListRow> findPropertyList(
            @Param("status") PropertyStatus status,
            @Param("city") String city);

    /** Host dashboard: every property of a host, DRAFT included, newest first. */
    List<Property> findByHost_IdOrderByCreatedAtDesc(Long hostId);

    /** Admin stats. */
    long countByStatus(PropertyStatus status);

    /**
     * SELECT ... FOR UPDATE on the property row.
     * Serialises concurrent booking attempts on the same property so that the
     * overlap check and the insert happen atomically (no double booking).
     */
    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Property p where p.id = :id")
    java.util.Optional<Property> findWithLockById(@Param("id") Long id);
}
