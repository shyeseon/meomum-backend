package com.mumeom.backend.domain.report.service.impl;

import com.mumeom.backend.common.exception.BusinessException;
import com.mumeom.backend.common.exception.ErrorCode;
import com.mumeom.backend.domain.record.entity.CourseRecord;
import com.mumeom.backend.domain.record.entity.TripRecord;
import com.mumeom.backend.domain.record.mapper.CourseRecordMapper;
import com.mumeom.backend.domain.record.mapper.TripRecordMapper;
import com.mumeom.backend.domain.report.domain.ComputedReport;
import com.mumeom.backend.domain.report.domain.FourAxisDelta;
import com.mumeom.backend.domain.report.service.ComputedReportService;
import com.mumeom.backend.domain.survey.entity.TripSurveyResponse;
import com.mumeom.backend.domain.survey.mapper.TripSurveyResponseMapper;
import com.mumeom.backend.domain.trip.entity.Trip;
import com.mumeom.backend.domain.trip.entity.TripItineraryItem;
import com.mumeom.backend.domain.trip.mapper.TripItineraryItemMapper;
import com.mumeom.backend.domain.trip.mapper.TripMapper;
import com.mumeom.backend.domain.wellness.mapper.WellnessTypeResultMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class ComputedReportServiceImpl implements ComputedReportService {

    private final TripMapper tripMapper;
    private final TripItineraryItemMapper itineraryItemMapper;
    private final CourseRecordMapper courseRecordMapper;
    private final TripRecordMapper tripRecordMapper;
    private final TripSurveyResponseMapper surveyResponseMapper;
    private final WellnessTypeResultMapper wellnessTypeResultMapper;

    public ComputedReportServiceImpl(TripMapper tripMapper, TripItineraryItemMapper itineraryItemMapper,
                                      CourseRecordMapper courseRecordMapper, TripRecordMapper tripRecordMapper,
                                      TripSurveyResponseMapper surveyResponseMapper,
                                      WellnessTypeResultMapper wellnessTypeResultMapper) {
        this.tripMapper = tripMapper;
        this.itineraryItemMapper = itineraryItemMapper;
        this.courseRecordMapper = courseRecordMapper;
        this.tripRecordMapper = tripRecordMapper;
        this.surveyResponseMapper = surveyResponseMapper;
        this.wellnessTypeResultMapper = wellnessTypeResultMapper;
    }

    @Override
    @Transactional(readOnly = true)
    public ComputedReport build(String tripId, String userId) {
        Trip trip = tripMapper.findByIdForUser(tripId, userId)
                .orElseThrow(() -> new BusinessException(ErrorCode.TRIP_NOT_FOUND));

        List<ComputedReport.CourseComputed> courses = buildCourses(tripId);
        FourAxisDelta tripDelta = buildTripDelta(tripId);
        ComputedReport.SurveyComputed survey = buildSurvey(tripId);
        String wellnessType = resolveWellnessType(trip, userId);

        boolean dataComplete = tripDelta != null && tripDelta.isComplete() && !courses.isEmpty()
                && courses.stream().allMatch(c -> "COMPLETE".equals(c.comparisonStatus()));

        return new ComputedReport(tripId, userId, trip.getTripTitle(), trip.getRegionName(),
                trip.getStartDate(), trip.getEndDate(), wellnessType, tripDelta, courses, survey, dataComplete);
    }

    private List<ComputedReport.CourseComputed> buildCourses(String tripId) {
        List<TripItineraryItem> items = itineraryItemMapper.findByTrip(tripId);
        List<CourseRecord> records = courseRecordMapper.findByTrip(tripId);

        Map<String, CourseRecord> beforeByItem = new HashMap<>();
        Map<String, CourseRecord> afterByItem = new HashMap<>();
        for (CourseRecord record : records) {
            if ("BEFORE".equals(record.getRecordPhase())) {
                beforeByItem.put(record.getItineraryItemId(), record);
            } else if ("AFTER".equals(record.getRecordPhase())) {
                afterByItem.put(record.getItineraryItemId(), record);
            }
        }

        List<ComputedReport.CourseComputed> courses = new ArrayList<>();
        for (TripItineraryItem item : items) {
            // 측정(전/후 4축)은 웰니스 프로그램에만 붙는다. 식당·이동 등은 리포트 카드 대상이 아니다.
            if (!"PROGRAM".equals(item.getItemType())) {
                continue;
            }
            CourseRecord before = beforeByItem.get(item.getItineraryItemId());
            CourseRecord after = afterByItem.get(item.getItineraryItemId());
            FourAxisDelta delta = FourAxisDelta.of(
                    scoreOf(before, ScoreAxis.BODY), scoreOf(after, ScoreAxis.BODY),
                    scoreOf(before, ScoreAxis.MENTAL), scoreOf(after, ScoreAxis.MENTAL),
                    scoreOf(before, ScoreAxis.VITALITY), scoreOf(after, ScoreAxis.VITALITY),
                    scoreOf(before, ScoreAxis.RECOVERY), scoreOf(after, ScoreAxis.RECOVERY));
            String comparisonStatus = delta.isComplete() ? "COMPLETE" : "INCOMPLETE";
            courses.add(new ComputedReport.CourseComputed(item.getItineraryItemId(), item.getTitleSnapshot(),
                    item.getDayNo(), item.getDisplayOrder(), delta, comparisonStatus));
        }
        return courses;
    }

    private FourAxisDelta buildTripDelta(String tripId) {
        List<TripRecord> records = tripRecordMapper.findByTrip(tripId);
        TripRecord before = records.stream().filter(r -> "BEFORE".equals(r.getRecordPhase())).findFirst().orElse(null);
        TripRecord after = records.stream().filter(r -> "AFTER".equals(r.getRecordPhase())).findFirst().orElse(null);
        if (before == null && after == null) {
            return null;
        }
        return FourAxisDelta.of(
                before == null ? null : before.getScoreBodyRelaxation(),
                after == null ? null : after.getScoreBodyRelaxation(),
                before == null ? null : before.getScoreMentalCalm(),
                after == null ? null : after.getScoreMentalCalm(),
                before == null ? null : before.getScoreVitality(),
                after == null ? null : after.getScoreVitality(),
                before == null ? null : before.getScoreRecoverySense(),
                after == null ? null : after.getScoreRecoverySense());
    }

    private ComputedReport.SurveyComputed buildSurvey(String tripId) {
        List<TripSurveyResponse> responses = surveyResponseMapper.findByTrip(tripId);
        TripSurveyResponse before = responses.stream()
                .filter(r -> "BEFORE".equals(r.getSurveyPhase())).findFirst().orElse(null);
        TripSurveyResponse after = responses.stream()
                .filter(r -> "AFTER".equals(r.getSurveyPhase())).findFirst().orElse(null);
        if (before == null && after == null) {
            return null;
        }
        return new ComputedReport.SurveyComputed(
                before == null ? null : before.getAnticipationScore(),
                after == null ? null : after.getImmersionScore(),
                after == null ? null : after.getSocialScore(),
                after == null ? null : after.getReminiscenceScore(),
                after == null ? null : after.getPostOverallScore(),
                after == null ? null : after.getFullProfileScore());
    }

    /** 여행 당시 유형 스냅샷(type_at_trip)을 우선 쓰고 없으면 현재 유형으로 폴백한다. */
    private String resolveWellnessType(Trip trip, String userId) {
        if (trip.getTypeAtTrip() != null) {
            return trip.getTypeAtTrip();
        }
        return wellnessTypeResultMapper.findCurrent(userId)
                .map(result -> result.getWellnessType())
                .orElse(null);
    }

    private enum ScoreAxis { BODY, MENTAL, VITALITY, RECOVERY }

    private static Short scoreOf(CourseRecord record, ScoreAxis axis) {
        if (record == null) {
            return null;
        }
        return switch (axis) {
            case BODY -> record.getScoreBodyRelaxation();
            case MENTAL -> record.getScoreMentalCalm();
            case VITALITY -> record.getScoreVitality();
            case RECOVERY -> record.getScoreRecoverySense();
        };
    }
}
