package com.mumeom.backend.domain.report.service.impl;

import com.mumeom.backend.domain.account.mapper.UserMapper;
import com.mumeom.backend.domain.record.mapper.CourseRecordMapper;
import com.mumeom.backend.domain.record.mapper.TripRecordMapper;
import com.mumeom.backend.domain.report.domain.ComputedReport;
import com.mumeom.backend.domain.report.service.ComputedReportService;
import com.mumeom.backend.domain.survey.mapper.TripSurveyResponseMapper;
import com.mumeom.backend.domain.trip.entity.Trip;
import com.mumeom.backend.domain.trip.entity.TripItineraryItem;
import com.mumeom.backend.domain.trip.mapper.TripItineraryItemMapper;
import com.mumeom.backend.domain.trip.mapper.TripMapper;
import com.mumeom.backend.support.DatabaseTest;
import com.mumeom.backend.support.Fixtures;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 가데이터(여행/코스 전후 기록/설문)를 넣고 computed_json 생성 로직을 검증한다.
 * AGENTS.md 3번 규칙: 숫자는 서버가 계산한다 — 이 계산 결과 밖의 숫자를 LLM이 만들 수 없다.
 */
class ComputedReportServiceImplIT extends DatabaseTest {

    @Autowired
    private ComputedReportService computedReportService;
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
    private TripSurveyResponseMapper surveyResponseMapper;

    @Test
    void 코스와_여행_전후_기록이_모두_있으면_dataComplete다() {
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

        ComputedReport report = computedReportService.build(trip.getTripId(), user.getUserId());

        assertThat(report.dataComplete()).isTrue();
        assertThat(report.tripDelta().bodyRelaxation().delta()).isEqualTo((short) 20);
        assertThat(report.courses()).hasSize(1);
        assertThat(report.courses().get(0).comparisonStatus()).isEqualTo("COMPLETE");
        assertThat(report.courses().get(0).delta().vitality().delta()).isEqualTo((short) 15);
        assertThat(report.wellnessType()).isEqualTo("FOREST");
    }

    @Test
    void 코스_AFTER_기록이_없으면_INCOMPLETE고_dataComplete는_false다() {
        var user = Fixtures.user();
        userMapper.insert(user);
        Trip trip = Fixtures.trip(user.getUserId());
        tripMapper.insert(trip);
        TripItineraryItem item = Fixtures.programItem(trip.getTripId(), user.getUserId(), 1, 0, "숲길명상");
        itineraryItemMapper.insert(item);

        courseRecordMapper.insert(Fixtures.courseRecord(user.getUserId(), trip.getTripId(),
                item.getItineraryItemId(), "BEFORE", 40, 50, 30, 35));

        ComputedReport report = computedReportService.build(trip.getTripId(), user.getUserId());

        assertThat(report.courses().get(0).comparisonStatus()).isEqualTo("INCOMPLETE");
        assertThat(report.dataComplete()).isFalse();
    }

    @Test
    void RESTAURANT_항목은_리포트_카드_대상이_아니다() {
        var user = Fixtures.user();
        userMapper.insert(user);
        Trip trip = Fixtures.trip(user.getUserId());
        tripMapper.insert(trip);
        TripItineraryItem restaurant = new TripItineraryItem(
                com.mumeom.backend.common.id.Ulid.generate(), trip.getTripId(), user.getUserId(), "RESTAURANT",
                1, null, null, 1, "산채비빔밥", null, null, null, null, null, null, null, null,
                java.time.Instant.now());
        itineraryItemMapper.insert(restaurant);

        ComputedReport report = computedReportService.build(trip.getTripId(), user.getUserId());

        assertThat(report.courses()).isEmpty();
    }

    @Test
    void 여행_전후_설문은_차이값을_계산하지_않고_병렬로만_담는다() {
        var user = Fixtures.user();
        userMapper.insert(user);
        Trip trip = Fixtures.trip(user.getUserId());
        tripMapper.insert(trip);
        surveyResponseMapper.insert(Fixtures.beforeSurvey(user.getUserId(), trip.getTripId(),
                BigDecimal.valueOf(50)));
        surveyResponseMapper.insert(Fixtures.afterSurvey(user.getUserId(), trip.getTripId(),
                BigDecimal.valueOf(70), BigDecimal.valueOf(65), BigDecimal.valueOf(60), BigDecimal.valueOf(66.67)));

        ComputedReport report = computedReportService.build(trip.getTripId(), user.getUserId());

        assertThat(report.survey().anticipationScore()).isEqualByComparingTo("50");
        assertThat(report.survey().immersionScore()).isEqualByComparingTo("70");
        assertThat(report.survey().socialScore()).isEqualByComparingTo("65");
        assertThat(report.survey().reminiscenceScore()).isEqualByComparingTo("60");
        assertThat(report.survey().postOverallScore()).isEqualByComparingTo("66.67");
    }
}
