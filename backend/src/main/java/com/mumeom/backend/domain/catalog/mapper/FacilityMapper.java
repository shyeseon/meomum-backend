package com.mumeom.backend.domain.catalog.mapper;

import com.mumeom.backend.domain.catalog.entity.Facility;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Optional;

@Mapper
public interface FacilityMapper {

    /** TourAPI LIST 동기화 UPSERT. 큐레이션 컬럼(wellness_type 등)은 SET 대상에서 제외한다. */
    void upsertFromApi(Facility facility);

    Optional<Facility> findById(@Param("facilityId") String facilityId);

    Optional<Facility> findByContentId(@Param("contentId") String contentId);

    List<Facility> findByTypeAndRegion(@Param("wellnessType") String wellnessType,
                                        @Param("ldongRegnCd") String ldongRegnCd,
                                        @Param("limit") int limit,
                                        @Param("offset") int offset);

    void deactivateNotSeenSince(@Param("cutoff") java.time.Instant cutoff);
}
