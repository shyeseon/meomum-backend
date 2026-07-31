package com.mumeom.backend.domain.report.service;

import com.mumeom.backend.domain.report.entity.ReportGenerationJob;
import com.mumeom.backend.domain.report.mapper.ReportGenerationJobMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * PENDING 조회(FOR UPDATE SKIP LOCKED) → GENERATING 전환 → computed_json 계산(서버) → LLM 호출 →
 * 숫자 검증 → SUCCEEDED/PARTIAL/FALLBACK. 실패 시 attempt_count++, 지수 백오프. 3회 실패 시 FALLBACK.
 * TODO: 실제 computed_json 계산 로직과 LLM 호출은 BACKEND.md 3.6·4.4절 확정 후 구현한다.
 */
@Component
public class ReportGenerationWorker {

    private static final Logger log = LoggerFactory.getLogger(ReportGenerationWorker.class);
    private static final int MAX_ATTEMPTS = 3;
    private static final String WORKER_ID = "worker-" + UUID.randomUUID();

    private final ReportGenerationJobMapper jobMapper;

    public ReportGenerationWorker(ReportGenerationJobMapper jobMapper) {
        this.jobMapper = jobMapper;
    }

    @Scheduled(fixedDelayString = "PT10S")
    @Transactional
    public void dispatch() {
        List<ReportGenerationJob> jobs = jobMapper.lockNextPending(10, WORKER_ID);
        for (ReportGenerationJob job : jobs) {
            process(job);
        }
    }

    private void process(ReportGenerationJob job) {
        jobMapper.markGenerating(job.getJobId(), WORKER_ID);
        try {
            // TODO: computed_json 계산 → LLM 호출 → 숫자 검증 → trip_reports/report_details 저장
            log.info("report generation stub processed jobId={}", job.getJobId());
            jobMapper.markSucceeded(job.getJobId(), "SUCCEEDED");
        } catch (Exception e) {
            log.error("report generation failed jobId={}", job.getJobId(), e);
            if (job.getAttemptCount() + 1 >= MAX_ATTEMPTS) {
                jobMapper.markSucceeded(job.getJobId(), "FALLBACK");
            } else {
                Instant nextRetry = Instant.now().plusSeconds(30L * (job.getAttemptCount() + 1));
                jobMapper.markFailedForRetry(job.getJobId(), "GENERATION_ERROR", nextRetry);
            }
        }
    }
}
