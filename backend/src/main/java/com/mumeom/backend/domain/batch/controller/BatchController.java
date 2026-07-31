package com.mumeom.backend.domain.batch.controller;

import com.mumeom.backend.common.response.ApiResponse;
import com.mumeom.backend.domain.batch.dto.SyncResultResponse;
import com.mumeom.backend.domain.batch.service.TourApiSyncService;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 내부 배치 트리거 엔드포인트. README "초기 데이터" 절의 curl 예시와 대응한다.
 * 운영 환경에서는 스케줄러 또는 내부망 전용 게이트웨이를 통해서만 호출되어야 한다.
 */
@RestController
@RequestMapping("/internal/batch")
public class BatchController {

    private final TourApiSyncService tourApiSyncService;

    public BatchController(TourApiSyncService tourApiSyncService) {
        this.tourApiSyncService = tourApiSyncService;
    }

    @PostMapping("/sync-facilities")
    public ApiResponse<SyncResultResponse> syncFacilities() {
        tourApiSyncService.syncFacilityList();
        return ApiResponse.ok(tourApiSyncService.syncFacilityDetail());
    }

    @PostMapping("/parse-programs")
    public ApiResponse<SyncResultResponse> parsePrograms() {
        return ApiResponse.ok(tourApiSyncService.parsePrograms());
    }
}
