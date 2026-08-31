package com.mumeom.backend.domain.batch.controller;

import com.mumeom.backend.common.response.ApiResponse;
import com.mumeom.backend.domain.batch.dto.SyncResultResponse;
import com.mumeom.backend.domain.batch.service.TourApiSyncService;
import com.mumeom.backend.domain.batch.service.WellnessClassificationService;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 내부 배치 트리거 엔드포인트. README "초기 데이터" 절의 curl 예시와 대응한다.
 * 운영 환경에서는 스케줄러 또는 내부망 전용 게이트웨이를 통해서만 호출되어야 한다.
 *
 * 실행 순서: sync-facilities(시설 LIST+DETAIL 수집) → classify-wellness-type(LLM 유형 분류)
 * → parse-programs(체험안내 텍스트에서 프로그램 후보 파싱).
 */
@RestController
@RequestMapping("/internal/batch")
public class BatchController {

    private final TourApiSyncService tourApiSyncService;
    private final WellnessClassificationService wellnessClassificationService;

    public BatchController(TourApiSyncService tourApiSyncService,
                            WellnessClassificationService wellnessClassificationService) {
        this.tourApiSyncService = tourApiSyncService;
        this.wellnessClassificationService = wellnessClassificationService;
    }

    @PostMapping("/sync-facilities")
    public ApiResponse<SyncResultResponse> syncFacilities() {
        tourApiSyncService.syncFacilityList();
        return ApiResponse.ok(tourApiSyncService.syncFacilityDetail());
    }

    /** LIST+DETAIL로 채운 시설 중 아직 사람이 확정하지 않은 것만 LLM으로 웰니스 유형을 분류한다. */
    @PostMapping("/classify-wellness-type")
    public ApiResponse<SyncResultResponse> classifyWellnessType() {
        return ApiResponse.ok(wellnessClassificationService.classifyUnconfirmed());
    }

    @PostMapping("/parse-programs")
    public ApiResponse<SyncResultResponse> parsePrograms() {
        return ApiResponse.ok(tourApiSyncService.parsePrograms());
    }
}
