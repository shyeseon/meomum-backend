package com.mumeom.backend.domain.report.domain;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * 리포트 생성에 필요한 모든 수치를 서버가 계산해 담은 값 객체 (computed_json의 원천).
 * LLM은 문장화만 담당하고, {@link #allowedNumbers()} 밖의 숫자를 새로 만들면 안전장치에 의해 폴백 처리된다.
 */
public record ComputedReport(
        String tripId,
        String userId,
        String tripTitle,
        String regionName,
        LocalDate startDate,
        LocalDate endDate,
        String wellnessType,
        FourAxisDelta tripDelta,
        List<CourseComputed> courses,
        SurveyComputed survey,
        boolean dataComplete
) {

    /** 일정 타임라인 중 item_type=PROGRAM(측정 대상)만 담는다. */
    public record CourseComputed(String itineraryItemId, String title, int dayNo, int displayOrder,
                                  FourAxisDelta delta, String comparisonStatus) {
    }

    /**
     * 여행 전(기대 회복)과 여행 후(몰입·교류·회상 회복)는 문항이 달라 차이값을 계산하지 않는다.
     * 네 점수를 병렬로만 보관한다.
     */
    public record SurveyComputed(BigDecimal anticipationScore, BigDecimal immersionScore,
                                  BigDecimal socialScore, BigDecimal reminiscenceScore,
                                  BigDecimal postOverallScore, BigDecimal fullProfileScore) {
    }

    /** LLM 응답에 등장해도 되는 숫자 전체 집합(문자열 형태). */
    public Set<String> allowedNumbers() {
        Set<String> numbers = new HashSet<>();
        if (tripDelta != null) {
            tripDelta.collectNumbers(numbers);
        }
        for (CourseComputed course : courses) {
            if (course.delta() != null) {
                course.delta().collectNumbers(numbers);
            }
            numbers.add(String.valueOf(course.dayNo()));
        }
        if (survey != null) {
            addIfPresent(numbers, survey.anticipationScore());
            addIfPresent(numbers, survey.immersionScore());
            addIfPresent(numbers, survey.socialScore());
            addIfPresent(numbers, survey.reminiscenceScore());
            addIfPresent(numbers, survey.postOverallScore());
            addIfPresent(numbers, survey.fullProfileScore());
        }
        if (startDate != null) {
            numbers.add(String.valueOf(startDate.getDayOfMonth()));
        }
        if (endDate != null) {
            numbers.add(String.valueOf(endDate.getDayOfMonth()));
        }
        numbers.add(String.valueOf(courses.size()));
        return numbers;
    }

    private static void addIfPresent(Set<String> numbers, BigDecimal value) {
        if (value == null) {
            return;
        }
        numbers.add(value.stripTrailingZeros().toPlainString());
        numbers.add(String.valueOf(value.intValue()));
    }
}
