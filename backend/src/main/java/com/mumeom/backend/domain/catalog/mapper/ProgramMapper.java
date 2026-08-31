package com.mumeom.backend.domain.catalog.mapper;

import com.mumeom.backend.domain.catalog.dto.NearbyProgramResponse;
import com.mumeom.backend.domain.catalog.entity.Program;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

@Mapper
public interface ProgramMapper {

    /** source_key 기준 UPSERT. DELETE 후 재삽입 금지 — program_id 유지가 목적. */
    void upsertBySourceKey(Program program);

    Optional<Program> findById(@Param("programId") String programId);

    /** 파싱 배치의 신규/갱신 카운트 판별용. */
    Optional<Program> findBySourceKey(@Param("sourceKey") String sourceKey);

    List<Program> findSelectableByFacility(@Param("facilityId") String facilityId);

    /** source_kind = 'PARSED'만 대상. VERIFIED·MANUAL은 수작업 결과이므로 배치가 비활성화하지 않는다. */
    int deactivateNotSeenSince(@Param("facilityId") String facilityId, @Param("cutoff") java.time.Instant cutoff);

    /**
     * originMapX/originMapY 기준 반경(radiusMeters, m) 내 다른 시설의 담을 수 있는 프로그램을 거리순으로 찾는다.
     * PostGIS ST_DWithin/ST_Distance 사용(facilities.map_x/map_y를 geography로 캐스팅). originFacilityId는 제외한다.
     */
    List<NearbyProgramResponse> findNearby(@Param("originFacilityId") String originFacilityId,
                                            @Param("mapX") BigDecimal mapX, @Param("mapY") BigDecimal mapY,
                                            @Param("radiusMeters") int radiusMeters);
}
