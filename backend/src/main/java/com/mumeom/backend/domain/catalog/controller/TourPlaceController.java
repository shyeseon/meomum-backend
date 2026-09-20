package com.mumeom.backend.domain.catalog.controller;

import com.mumeom.backend.common.response.ApiResponse;
import com.mumeom.backend.domain.catalog.dto.TourPlaceDetailResponse;
import com.mumeom.backend.domain.catalog.service.impl.TourApiPlaceDetailClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 시설 주변(맛집/관광지/숙소) 추천 목록({@code /api/facilities/{facilityId}/nearby})의 한 항목 상세.
 * TourAPI contentId 기준으로 그 자리에서 조회해서 응답에만 쓰고 버린다(캐시·저장 없음).
 */
@RestController
public class TourPlaceController {

    private final TourApiPlaceDetailClient tourApiPlaceDetailClient;

    public TourPlaceController(TourApiPlaceDetailClient tourApiPlaceDetailClient) {
        this.tourApiPlaceDetailClient = tourApiPlaceDetailClient;
    }

    @GetMapping("/api/tour-places/{contentId}")
    public ApiResponse<TourPlaceDetailResponse> getDetail(@PathVariable String contentId,
                                                            @RequestParam String contentTypeId) {
        return ApiResponse.ok(tourApiPlaceDetailClient.fetch(contentId, contentTypeId));
    }
}
