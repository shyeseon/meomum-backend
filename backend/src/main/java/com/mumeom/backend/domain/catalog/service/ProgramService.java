package com.mumeom.backend.domain.catalog.service;

import com.mumeom.backend.domain.catalog.dto.NearbyProgramResponse;
import com.mumeom.backend.domain.catalog.entity.Program;

import java.util.List;

public interface ProgramService {

    Program getById(String programId);

    List<Program> getSelectableByFacility(String facilityId);

    /** originFacilityId 기준 3km 이내에서 찾고, 결과가 2개 미만이면 5km까지 넓혀서 다시 찾는다. */
    List<NearbyProgramResponse> getNearby(String originFacilityId);
}
