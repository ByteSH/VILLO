package com.connect.villo.repository;

import com.connect.villo.entity.PropertyImage;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface PropertyImageRepository extends JpaRepository<PropertyImage, Long> {

    interface CoverRow {
        Long getPropertyId();
        String getImageKey();
    }

    @Query("""
        select i.property.id as propertyId, i.imageKey as imageKey
        from PropertyImage i
        where i.property.id in :ids and i.cover = true
        """)
    List<CoverRow> findCovers(@Param("ids") List<Long> ids);

    List<PropertyImage> findByProperty_IdOrderBySortOrderAsc(Long propertyId);

    Optional<PropertyImage> findFirstByProperty_IdAndCoverTrue(Long propertyId);

    /** Scoped lookup: the image must belong to that property (prevents cross-property access). */
    Optional<PropertyImage> findByIdAndProperty_Id(Long id, Long propertyId);

    long countByProperty_Id(Long propertyId);

    boolean existsByProperty_IdAndCoverTrue(Long propertyId);
}
