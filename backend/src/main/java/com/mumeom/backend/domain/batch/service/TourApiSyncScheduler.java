package com.mumeom.backend.domain.batch.service;

import com.mumeom.backend.domain.batch.dto.SyncResultResponse;
import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * TourAPI 시설·프로그램 배치를 매일 한 번 자동으로 순서대로 돌린다.
 * (구 수동 트리거 {@code /internal/batch/*}를 대체한다 — BATCH_JOBS.md §2 참고)
 *
 * 순서를 반드시 지켜야 한다 — ②는 ①이 채운 시설을, ③은 ①이 채운 expGuideRaw를 대상으로 한다.
 * ① syncFacilityList   — TourAPI areaBasedList2로 시설 목록 UPSERT (content_id 기준)
 * ② syncFacilityDetail — detailIntro2/detailCommon2로 운영정보·expguide·overview 보강
 * ③ classifyUnconfirmed — 아직 사람이 확정하지 않은 시설만 LLM으로 wellness_type 분류
 * ④ parsePrograms      — expguide 파싱 → programs UPSERT (source_key 기준)
 *
 * 한 단계가 실패해도 다음 단계는 계속 시도한다(예: LLM 분류가 실패해도 프로그램 파싱은 별개로 값어치가 있다).
 * 실패는 로그로만 남기고 다음날 스케줄에서 다시 전체를 재시도한다.
 */
@Component
public class TourApiSyncScheduler {

    private static final Logger log = LoggerFactory.getLogger(TourApiSyncScheduler.class);

    private final TourApiSyncService tourApiSyncService;
    private final WellnessClassificationService wellnessClassificationService;

    public TourApiSyncScheduler(TourApiSyncService tourApiSyncService,
                                 WellnessClassificationService wellnessClassificationService) {
        this.tourApiSyncService = tourApiSyncService;
        this.wellnessClassificationService = wellnessClassificationService;
    }

    /** 매일 새벽 4시(서버 로컬 타임존) 1회. TourAPI·LLM 호출이 겹치므로 최대 2시간까지 잠금을 보장한다. */
    @Scheduled(cron = "0 0 4 * * *")
    @SchedulerLock(name = "tourApiDailySync", lockAtMostFor = "PT2H", lockAtLeastFor = "PT1M")
    public void runDailySync() {
        log.info("TourAPI 일일 동기화 시작");

        runStep("syncFacilityList", tourApiSyncService::syncFacilityList);
        runStep("syncFacilityDetail", tourApiSyncService::syncFacilityDetail);
        runStep("classifyUnconfirmed", wellnessClassificationService::classifyUnconfirmed);
        runStep("parsePrograms", tourApiSyncService::parsePrograms);

        log.info("TourAPI 일일 동기화 종료");
    }

    private void runStep(String stepName, java.util.function.Supplier<SyncResultResponse> step) {
        try {
            SyncResultResponse result = step.get();
            log.info("배치 단계 완료: step={}, total={}, inserted={}, updated={}, deactivated={}",
                    stepName, result.totalCount(), result.insertedCount(), result.updatedCount(), result.deactivatedCount());
        } catch (Exception e) {
            // 한 단계가 실패해도 나머지 단계는 계속 시도한다 — 실패는 로그로만 남기고 다음날 스케줄에서 전체 재시도.
            log.warn("배치 단계 실패: step={}", stepName, e);
        }
    }
}
