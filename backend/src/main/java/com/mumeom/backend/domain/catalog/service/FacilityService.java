package com.mumeom.backend.domain.catalog.service;

import com.mumeom.backend.domain.catalog.dto.NearbyPlaceResponse;
import com.mumeom.backend.domain.catalog.entity.Facility;

import java.util.List;

public interface FacilityService {

    Facility getById(String facilityId);

    List<Facility> search(String wellnessType, String ldongRegnCd, int page, int size);

    /** category: RESTAURANT(맛집) | TOUR_SPOT(관광지). radiusMeters: 검색 반경(m). */
    List<NearbyPlaceResponse> getNearby(String facilityId, String category, int radiusMeters);
}
