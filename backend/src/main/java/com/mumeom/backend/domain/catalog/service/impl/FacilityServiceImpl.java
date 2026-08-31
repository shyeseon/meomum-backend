package com.mumeom.backend.domain.catalog.service.impl;

import com.mumeom.backend.common.exception.BusinessException;
import com.mumeom.backend.common.exception.ErrorCode;
import com.mumeom.backend.domain.catalog.dto.NearbyPlaceResponse;
import com.mumeom.backend.domain.catalog.entity.Facility;
import com.mumeom.backend.domain.catalog.mapper.FacilityMapper;
import com.mumeom.backend.domain.catalog.service.FacilityService;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

@Service
public class FacilityServiceImpl implements FacilityService {

    private static final Map<String, String> CATEGORY_TO_CONTENT_TYPE = Map.of(
            "RESTAURANT", TourApiNearbyClient.CONTENT_TYPE_RESTAURANT,
            "TOUR_SPOT", TourApiNearbyClient.CONTENT_TYPE_TOUR_SPOT,
            "STAY", TourApiNearbyClient.CONTENT_TYPE_STAY
    );

    private final FacilityMapper facilityMapper;
    private final TourApiNearbyClient tourApiNearbyClient;

    public FacilityServiceImpl(FacilityMapper facilityMapper, TourApiNearbyClient tourApiNearbyClient) {
        this.facilityMapper = facilityMapper;
        this.tourApiNearbyClient = tourApiNearbyClient;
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

    @Override
    public List<NearbyPlaceResponse> getNearby(String facilityId, String category, int radiusMeters) {
        String contentTypeId = CATEGORY_TO_CONTENT_TYPE.get(category);
        if (contentTypeId == null) {
            throw new BusinessException(ErrorCode.INVALID_INPUT, "category는 RESTAURANT, TOUR_SPOT, STAY 중 하나여야 합니다.");
        }
        Facility facility = getById(facilityId);
        return tourApiNearbyClient.findNearby(facility.getMapX(), facility.getMapY(), contentTypeId, radiusMeters);
    }
}
