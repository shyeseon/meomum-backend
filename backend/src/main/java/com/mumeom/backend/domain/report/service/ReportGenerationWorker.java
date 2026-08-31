package com.mumeom.backend.domain.report.service;

import com.mumeom.backend.common.id.Ulid;
import com.mumeom.backend.domain.report.domain.ComputedReport;
import com.mumeom.backend.domain.report.domain.FallbackReportTemplate;
import com.mumeom.backend.domain.report.domain.ReportJsonValidator;
import com.mumeom.backend.domain.report.domain.ReportNarrative;
import com.mumeom.backend.domain.report.domain.ReportPromptFactory;
import com.mumeom.backend.domain.report.entity.ReportDetail;
import com.mumeom.backend.domain.report.entity.ReportGenerationJob;
import com.mumeom.backend.domain.report.entity.TripReport;
import com.mumeom.backend.domain.report.mapper.ReportGenerationJobMapper;
import com.mumeom.backend.domain.report.mapper.TripReportMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * PENDING 조회(FOR UPDATE SKIP LOCKED) → GENERATING 전환 → computed_json 계산(서버) → LLM 호출 →
 * 숫자 검증 → SUCCEEDED/PARTIAL/FALLBACK. 실패 시 attempt_count++, 지수 백오프. 3회 실패 시 FALLBACK.
 * (BACKEND.md 3.6·4.4절)
 */
@Component
public class ReportGenerationWorker {

    private static final Logger log = LoggerFactory.getLogger(ReportGenerationWorker.class);
    private static final int MAX_ATTEMPTS = 3;
    private static final String PROMPT_VERSION = "v1";
    private static final String WORKER_ID = "worker-" + UUID.randomUUID();

    private final ReportGenerationJobMapper jobMapper;
    private final TripReportMapper tripReportMapper;
    private final ComputedReportService computedReportService;
    private final LlmReportClient llmReportClient;
    // Spring이 구성한 빈을 쓴다 — JavaTimeModule(LocalDate 등)이 등록돼 있어야 ComputedReport 직렬화가 된다.
    private final ObjectMapper objectMapper;

    public ReportGenerationWorker(ReportGenerationJobMapper jobMapper, TripReportMapper tripReportMapper,
                                   ComputedReportService computedReportService, LlmReportClient llmReportClient,
                                   ObjectMapper objectMapper) {
        this.jobMapper = jobMapper;
        this.tripReportMapper = tripReportMapper;
        this.computedReportService = computedReportService;
        this.llmReportClient = llmReportClient;
        this.objectMapper = objectMapper;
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

        ComputedReport computed;
        try {
            // 숫자는 서버가 계산한다 — LLM은 이 결과 밖의 수치를 만들어낼 수 없다.
            computed = computedReportService.build(job.getTripId(), job.getUserId());
        } catch (Exception e) {
            log.warn("report computed_json build failed: jobId={}", job.getJobId(), e);
            // 계산 자체가 안 되면(여행 데이터 이상 등) 폴백 문구를 지어낼 근거도 없으므로 재시도 소진 시 FAILED로 끝낸다.
            retryOrTerminate(job, "COMPUTE_ERROR", null);
            return;
        }

        try {
            LlmReportClient.LlmReportResult result = llmReportClient.generateNarrative(
                    ReportPromptFactory.systemPrompt(), ReportPromptFactory.userPrompt(computed));
            ReportNarrative narrative = ReportJsonValidator.parse(result.rawText());

            if (ReportJsonValidator.hasFabricatedNumber(narrative, computed.allowedNumbers())) {
                // 안전장치(BACKEND.md 3.6절): 서버가 주지 않은 숫자 등장 → 재시도 없이 규칙 기반 폴백으로 즉시 대체.
                log.warn("llm output contained a number outside computed_json: jobId={}", job.getJobId());
                saveAndComplete(job, computed, FallbackReportTemplate.generate(computed), "FALLBACK", null, null);
                return;
            }

            // 카드 중 일부가 비었거나(PARTIAL) 원본 기록 자체가 부족하면 SUCCEEDED로 올리지 않는다.
            String status = (narrative.hasAllFields() && computed.dataComplete()) ? "SUCCEEDED" : "PARTIAL";
            saveAndComplete(job, computed, narrative, status, result.modelName(), PROMPT_VERSION);
        } catch (Exception e) {
            log.warn("report generation failed: jobId={}", job.getJobId(), e);
            retryOrTerminate(job, "GENERATION_ERROR", computed);
        }
    }

    /**
     * 3회 재시도 실패 시 처리한다. computed_json이 이미 있으면(LLM 호출/파싱 실패) 규칙 기반 FALLBACK으로 마무리하고,
     * 계산 자체가 실패했다면(폴백 문구를 지을 근거가 없음) FAILED로 종료한다.
     */
    private void retryOrTerminate(ReportGenerationJob job, String errorCode, ComputedReport computed) {
        if (job.getAttemptCount() + 1 >= MAX_ATTEMPTS) {
            if (computed != null) {
                saveAndComplete(job, computed, FallbackReportTemplate.generate(computed), "FALLBACK", null, null);
            } else {
                jobMapper.markSucceeded(job.getJobId(), "FAILED");
            }
            return;
        }
        Instant nextRetry = Instant.now().plusSeconds(30L * (job.getAttemptCount() + 1));
        jobMapper.markFailedForRetry(job.getJobId(), errorCode, nextRetry);
    }

    private void saveAndComplete(ReportGenerationJob job, ComputedReport computed, ReportNarrative narrative,
                                  String status, String modelName, String promptVersion) {
        try {
            String reportId = Ulid.generate();
            TripReport report = new TripReport(reportId, job.getTripId(), job.getUserId(), job.getJobId(),
                    writeJson(computed), writeJson(narrative), narrative.headline(), narrative.healingSummary(),
                    truncate(narrative.nextSuggestion(), 300), promptVersion, modelName, Instant.now());
            tripReportMapper.insert(report);

            int displayOrder = 0;
            for (ComputedReport.CourseComputed course : computed.courses()) {
                ReportDetail detail = new ReportDetail(Ulid.generate(), reportId, course.itineraryItemId(),
                        displayOrder++,
                        course.delta().bodyRelaxation().before(), course.delta().bodyRelaxation().after(),
                        course.delta().mentalCalm().before(), course.delta().mentalCalm().after(),
                        course.delta().vitality().before(), course.delta().vitality().after(),
                        course.delta().recoverySense().before(), course.delta().recoverySense().after(),
                        course.comparisonStatus(), null);
                tripReportMapper.insertDetail(detail);
            }
            jobMapper.markSucceeded(job.getJobId(), status);
        } catch (Exception e) {
            // 저장 단계 실패는 LLM/규칙 텍스트와 무관한 인프라 문제이므로 재시도 대상으로 되돌린다.
            log.warn("report save failed: jobId={}", job.getJobId(), e);
            Instant nextRetry = Instant.now().plusSeconds(30L * (job.getAttemptCount() + 1));
            jobMapper.markFailedForRetry(job.getJobId(), "SAVE_ERROR", nextRetry);
        }
    }

    private String writeJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (Exception e) {
            throw new IllegalStateException("리포트 JSON 직렬화 실패", e);
        }
    }

    private static String truncate(String value, int maxLength) {
        if (value == null || value.length() <= maxLength) {
            return value;
        }
        return value.substring(0, maxLength);
    }
}
