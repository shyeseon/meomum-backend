package com.mumeom.backend.domain.catalog.mapper;

import com.mumeom.backend.domain.catalog.entity.Program;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Optional;

@Mapper
public interface ProgramMapper {

    /** source_key 기준 UPSERT. DELETE 후 재삽입 금지 — program_id 유지가 목적. */
    void upsertBySourceKey(Program program);

    Optional<Program> findById(@Param("programId") String programId);

    List<Program> findSelectableByFacility(@Param("facilityId") String facilityId);

    void deactivateNotSeenSince(@Param("facilityId") String facilityId, @Param("cutoff") java.time.Instant cutoff);
}
