package com.mumeom.backend.domain.catalog.service.impl;

import com.mumeom.backend.common.exception.BusinessException;
import com.mumeom.backend.common.exception.ErrorCode;
import com.mumeom.backend.domain.catalog.dto.NearbyProgramResponse;
import com.mumeom.backend.domain.catalog.entity.Facility;
import com.mumeom.backend.domain.catalog.entity.Program;
import com.mumeom.backend.domain.catalog.mapper.FacilityMapper;
import com.mumeom.backend.domain.catalog.mapper.ProgramMapper;
import com.mumeom.backend.domain.catalog.service.ProgramService;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class ProgramServiceImpl implements ProgramService {

    private static final int NEARBY_RADIUS_M = 3000;
    private static final int NEARBY_RADIUS_FALLBACK_M = 5000;
    private static final int NEARBY_MIN_RESULTS = 2;

    private final ProgramMapper programMapper;
    private final FacilityMapper facilityMapper;

    public ProgramServiceImpl(ProgramMapper programMapper, FacilityMapper facilityMapper) {
        this.programMapper = programMapper;
        this.facilityMapper = facilityMapper;
    }

    @Override
    public Program getById(String programId) {
        return programMapper.findById(programId)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND, "프로그램을 찾을 수 없습니다."));
    }

    @Override
    public List<Program> getSelectableByFacility(String facilityId) {
        return programMapper.findSelectableByFacility(facilityId);
    }

    @Override
    public List<NearbyProgramResponse> getNearby(String originFacilityId) {
        Facility origin = facilityMapper.findById(originFacilityId)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND, "시설을 찾을 수 없습니다."));
        if (origin.getMapX() == null || origin.getMapY() == null) {
            return List.of();
        }

        List<NearbyProgramResponse> nearby =
                programMapper.findNearby(originFacilityId, origin.getMapX(), origin.getMapY(), NEARBY_RADIUS_M);
        // 3km 내 결과가 부족하면(1~2개) 5km까지 넓혀서 다시 찾는다.
        if (nearby.size() < NEARBY_MIN_RESULTS) {
            nearby = programMapper.findNearby(originFacilityId, origin.getMapX(), origin.getMapY(),
                    NEARBY_RADIUS_FALLBACK_M);
        }
        return nearby;
    }
}
