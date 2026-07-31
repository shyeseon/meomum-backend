package com.mumeom.backend.domain.catalog.service.impl;

import com.mumeom.backend.common.exception.BusinessException;
import com.mumeom.backend.common.exception.ErrorCode;
import com.mumeom.backend.domain.catalog.entity.Facility;
import com.mumeom.backend.domain.catalog.mapper.FacilityMapper;
import com.mumeom.backend.domain.catalog.service.FacilityService;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class FacilityServiceImpl implements FacilityService {

    private final FacilityMapper facilityMapper;

    public FacilityServiceImpl(FacilityMapper facilityMapper) {
        this.facilityMapper = facilityMapper;
    }

    @Override
    public Facility getById(String facilityId) {
        return facilityMapper.findById(facilityId)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND, "시설을 찾을 수 없습니다."));
    }

    @Override
    public List<Facility> search(String wellnessType, String ldongRegnCd, int page, int size) {
        return facilityMapper.findByTypeAndRegion(wellnessType, ldongRegnCd, size, page * size);
    }
}
