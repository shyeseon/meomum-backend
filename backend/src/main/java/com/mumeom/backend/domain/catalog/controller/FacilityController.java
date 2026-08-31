package com.mumeom.backend.domain.catalog.controller;

import com.mumeom.backend.common.response.ApiResponse;
import com.mumeom.backend.domain.catalog.dto.FacilityResponse;
import com.mumeom.backend.domain.catalog.dto.NearbyPlaceResponse;
import com.mumeom.backend.domain.catalog.service.FacilityService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/facilities")
public class FacilityController {

    private final FacilityService facilityService;

    public FacilityController(FacilityService facilityService) {
        this.facilityService = facilityService;
    }

    @GetMapping
    public ApiResponse<List<FacilityResponse>> search(@RequestParam(required = false) String wellnessType,
                                                        @RequestParam(required = false) String regionCode,
                                                        @RequestParam(defaultValue = "0") int page,
                                                        @RequestParam(defaultValue = "20") int size) {
        List<FacilityResponse> response = facilityService.search(wellnessType, regionCode, page, size)
                .stream().map(FacilityResponse::from).toList();
        return ApiResponse.ok(response);
    }

    @GetMapping("/{facilityId}")
    public ApiResponse<FacilityResponse> getDetail(@PathVariable String facilityId) {
        return ApiResponse.ok(FacilityResponse.from(facilityService.getById(facilityId)));
    }

    /** category: RESTAURANT(맛집) | TOUR_SPOT(관광지) | STAY(숙소). 이 시설 좌표 기준 반경(m) 내 TourAPI 결과를 거리순으로 준다. */
    @GetMapping("/{facilityId}/nearby")
    public ApiResponse<List<NearbyPlaceResponse>> getNearby(@PathVariable String facilityId,
                                                              @RequestParam String category,
                                                              @RequestParam(defaultValue = "1000") int radius) {
        return ApiResponse.ok(facilityService.getNearby(facilityId, category, radius));
    }
}
