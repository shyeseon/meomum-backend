package com.mumeom.backend.domain.report.service;

import com.mumeom.backend.common.id.Ulid;
import com.mumeom.backend.domain.account.mapper.UserMapper;
import com.mumeom.backend.domain.record.mapper.CourseRecordMapper;
import com.mumeom.backend.domain.record.mapper.TripRecordMapper;
import com.mumeom.backend.domain.report.entity.ReportGenerationJob;
import com.mumeom.backend.domain.report.entity.TripReport;
import com.mumeom.backend.domain.report.mapper.ReportGenerationJobMapper;
import com.mumeom.backend.domain.report.mapper.TripReportMapper;
import com.mumeom.backend.domain.trip.entity.Trip;
import com.mumeom.backend.domain.trip.entity.TripItineraryItem;
import com.mumeom.backend.domain.trip.mapper.TripItineraryItemMapper;
import com.mumeom.backend.domain.trip.mapper.TripMapper;
import com.mumeom.backend.support.DatabaseTest;
import com.mumeom.backend.support.Fixtures;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.jdbc.core.JdbcTemplate;

import java.time.Instant;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Supplier;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * PENDING → GENERATING → (LLM 호출) → SUCCEEDED/PARTIAL/FALLBACK/FAILED 전이를 가데이터로 검증한다.
 * (docs/TESTING.md 3.7절, BACKEND.md 3.6·4.4절)
 * 실제 Anthropic API를 호출하지 않도록 LlmReportClient를 스텁으로 교체한다(@Primary).
 */
@Import(ReportGenerationWorkerIT.StubLlmConfig.class)
class ReportGenerationWorkerIT extends DatabaseTest {

    @Autowired
    private ReportGenerationWorker worker;
    @Autowired
    private ReportGenerationJobMapper jobMapper;
    @Autowired
    private TripReportMapper tripReportMapper;
    @Autowired
    private UserMapper userMapper;
    @Autowired
    private TripMapper tripMapper;
    @Autowired
    private TripItineraryItemMapper itineraryItemMapper;
    @Autowired
    private CourseRecordMapper courseRecordMapper;
    @Autowired
    private TripRecordMapper tripRecordMapper;
    @Autowired
    private StubLlmReportClient stubLlmReportClient;
    @Autowired
    private JdbcTemplate jdbcTemplate;

    private static final String VALID_NARRATIVE = """
            {
              "headline": "이번 여행에서 몸과 마음이 편안해졌어요.",
              "bestMoment": "숲길명상에서 가장 큰 변화가 있었어요.",
              "typeInsight": "당신은 숲에 머무는 사람이에요.",
              "healingSummary": "전체적으로 이완감이 늘었어요.",
              "nextSuggestion": "다음에도 이렇게 기록해보세요."
            }
            """;

    @Test
    void 정상_응답이면_SUCCEEDED로_리포트가_저장된다() {
        var ctx = tripWithCompleteRecord();
        jobMapper.insert(Fixtures.pendingJob(ctx.trip().getTripId(), ctx.user()));
        stubLlmReportClient.nextReturns(VALID_NARRATIVE);

        worker.dispatch();

        ReportGenerationJob job = jobMapper.findActiveByTrip(ctx.trip().getTripId()).orElse(null);
        assertThat(job).as("작업이 완료되면 활성 상태(PENDING/GENERATING)에서 빠진다").isNull();
        assertJobStatus(ctx.trip().getTripId(), "SUCCEEDED");

        TripReport report = tripReportMapper.findByTrip(ctx.trip().getTripId()).orElseThrow();
        assertThat(report.getSummaryText()).contains("편안해졌어요");
        assertThat(report.getStoryText()).contains("이완감이 늘었어요");
        assertThat(report.getRecommendedActivity()).contains("기록해보세요");
    }

    @Test
    void LLM_응답에_서버가_주지_않은_숫자가_있으면_FALLBACK으로_대체한다() {
        var ctx = tripWithCompleteRecord();
        jobMapper.insert(Fixtures.pendingJob(ctx.trip().getTripId(), ctx.user()));
        String fabricated = VALID_NARRATIVE.replace("몸과 마음이", "몸과 마음이 무려 999만큼");
        stubLlmReportClient.nextReturns(fabricated);

        worker.dispatch();

        assertJobStatus(ctx.trip().getTripId(), "FALLBACK");
        TripReport report = tripReportMapper.findByTrip(ctx.trip().getTripId()).orElseThrow();
        // FallbackReportTemplate이 만든 문구는 computed_json의 실제 변화량(+20)만 언급한다.
        assertThat(report.getStoryText()).contains("+20");
        assertThat(report.getStoryText()).doesNotContain("999");
    }

    @Test
    void 카드가_일부_비어있으면_PARTIAL이다() {
        var ctx = tripWithCompleteRecord();
        jobMapper.insert(Fixtures.pendingJob(ctx.trip().getTripId(), ctx.user()));
        String missingField = VALID_NARRATIVE.replace("\"nextSuggestion\": \"다음에도 이렇게 기록해보세요.\"",
                "\"nextSuggestion\": \"\"");
        stubLlmReportClient.nextReturns(missingField);

        worker.dispatch();

        assertJobStatus(ctx.trip().getTripId(), "PARTIAL");
    }

    @Test
    void 계산_자체가_불가능하면_재시도_소진_후_FAILED다() {
        // job.userId가 여행 소유자와 다르면 findByIdForUser가 못 찾아 COMPUTE_ERROR가 반복된다.
        var owner = Fixtures.user();
        userMapper.insert(owner);
        Trip trip = Fixtures.trip(owner.getUserId());
        tripMapper.insert(trip);
        var stranger = Fixtures.user();
        userMapper.insert(stranger);

        String jobId = Ulid.generate();
        jobMapper.insert(new ReportGenerationJob(jobId, trip.getTripId(), stranger.getUserId(), "PENDING",
                "hash-1", 0, Instant.now()));

        worker.dispatch();
        assertJobRawStatus(jobId, "PENDING");
        // 재시도 대기시간을 기다리지 않고 즉시 재시도하도록 next_retry_at을 지운다.
        jdbcTemplate.update("UPDATE report_generation_jobs SET next_retry_at = NULL WHERE job_id = ?", jobId);

        worker.dispatch();
        assertJobRawStatus(jobId, "PENDING");
        jdbcTemplate.update("UPDATE report_generation_jobs SET next_retry_at = NULL WHERE job_id = ?", jobId);

        worker.dispatch();
        assertJobRawStatus(jobId, "FAILED");
        assertThat(tripReportMapper.findByTrip(trip.getTripId())).isEmpty();
    }

    private void assertJobStatus(String tripId, String expected) {
        Optional<ReportGenerationJob> active = jobMapper.findActiveByTrip(tripId);
        assertThat(active).as("완료된 작업은 활성 상태 목록에 없어야 한다").isEmpty();
        String status = jdbcTemplate.queryForObject(
                "SELECT status FROM report_generation_jobs WHERE trip_id = ?", String.class, tripId);
        assertThat(status).isEqualTo(expected);
    }

    private void assertJobRawStatus(String jobId, String expected) {
        String status = jdbcTemplate.queryForObject(
                "SELECT status FROM report_generation_jobs WHERE job_id = ?", String.class, jobId);
        assertThat(status).isEqualTo(expected);
    }

    private TripContext tripWithCompleteRecord() {
        var user = Fixtures.user();
        userMapper.insert(user);
        Trip trip = Fixtures.trip(user.getUserId());
        tripMapper.insert(trip);
        TripItineraryItem item = Fixtures.programItem(trip.getTripId(), user.getUserId(), 1, 0, "숲길명상");
        itineraryItemMapper.insert(item);
        courseRecordMapper.insert(Fixtures.courseRecord(user.getUserId(), trip.getTripId(),
                item.getItineraryItemId(), "BEFORE", 40, 50, 30, 35));
        courseRecordMapper.insert(Fixtures.courseRecord(user.getUserId(), trip.getTripId(),
                item.getItineraryItemId(), "AFTER", 60, 55, 45, 50));
        tripRecordMapper.insert(Fixtures.tripRecord(user.getUserId(), trip.getTripId(), "BEFORE", 40, 50, 30, 35));
        tripRecordMapper.insert(Fixtures.tripRecord(user.getUserId(), trip.getTripId(), "AFTER", 60, 55, 45, 50));
        return new TripContext(trip, user.getUserId());
    }

    private record TripContext(Trip trip, String user) {
    }

    @TestConfiguration
    static class StubLlmConfig {
        @Bean
        @Primary
        StubLlmReportClient stubLlmReportClient() {
            return new StubLlmReportClient();
        }
    }

    /** 실제 Anthropic API 대신 테스트가 지정한 응답을 그대로 돌려주는 스텁. */
    static class StubLlmReportClient implements LlmReportClient {
        private final AtomicReference<Supplier<LlmReportResult>> next = new AtomicReference<>();

        void nextReturns(String rawText) {
            next.set(() -> new LlmReportResult(rawText, "stub-model"));
        }

        @Override
        public LlmReportResult generateNarrative(String systemPrompt, String userPrompt) {
            Supplier<LlmReportResult> supplier = next.get();
            if (supplier == null) {
                throw new LlmCallException("스텁 응답이 설정되지 않음");
            }
            return supplier.get();
        }
    }
}
