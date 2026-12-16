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
}
