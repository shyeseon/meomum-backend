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

    /** PARSE_PROGRAM 배치 대상. 활성 + exp_guide_raw가 있는 시설만 순회한다. */
    List<Facility> findAllActiveWithExpGuide();

    /** DETAIL_INTRO/DETAIL_COMMON 배치 대상. LIST 단계에서만 채워지고 상세 정보가 비어있는 시설. */
    List<Facility> findAllActiveNeedingDetail();

    /** 웰니스 유형 LLM 분류 배치 대상. 아직 사람이 확정하지 않은(is_type_confirmed=false) 시설. */
    List<Facility> findAllActiveUnclassified();

    /**
     * LLM 분류 결과를 반영하는 전용 쓰기 — upsertFromApi(동기화)와 분리된 것이 핵심이다.
     * 동기화는 큐레이션 컬럼을 절대 건드리지 않지만, 이 메서드는 그 큐레이션 컬럼(wellness_type,
     * is_type_confirmed)을 "처음 채워 넣는" 명시적 분류 단계 전용이다. 이후 사람이 재검토해 덮어쓸 수 있다.
     */
    void confirmWellnessType(@Param("facilityId") String facilityId, @Param("wellnessType") String wellnessType);

    void deactivateNotSeenSince(@Param("cutoff") java.time.Instant cutoff);
}
