package com.mumeom.backend.domain.report.domain;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * allowedNumbers()는 ReportJsonValidator가 LLM 응답의 조작 숫자를 판정하는 기준 집합이다.
 * 여기 빠진 숫자가 있으면 정상 응답도 폴백 처리되고, 여분의 숫자가 있으면 안전장치가 뚫린다.
 */
class ComputedReportTest {

    @Test
    void 축별_전후값과_변화량이_모두_포함된다() {
        FourAxisDelta tripDelta = FourAxisDelta.of(
                (short) 40, (short) 60, (short) 50, (short) 55, (short) 30, (short) 45, (short) 35, (short) 50);
        ComputedReport report = new ComputedReport("trip-1", "user-1", "제목", "지역",
                LocalDate.of(2026, 6, 13), LocalDate.of(2026, 6, 14), "FOREST",
                tripDelta, List.of(), null, false);

        Set<String> numbers = report.allowedNumbers();

        assertThat(numbers).contains("40", "60", "20", "50", "55", "5", "30", "45", "15", "35");
    }

    @Test
    void 설문_점수는_정수와_소수_표현을_모두_포함한다() {
        ComputedReport.SurveyComputed survey = new ComputedReport.SurveyComputed(
                BigDecimal.valueOf(66.67), null, null, null, null, null);
        ComputedReport report = new ComputedReport("trip-1", "user-1", "제목", null, null, null, null,
                null, List.of(), survey, false);

        Set<String> numbers = report.allowedNumbers();

        assertThat(numbers).contains("66.67", "66");
    }

    @Test
    void 코스_개수와_일자도_허용_숫자에_포함된다() {
        ComputedReport.CourseComputed course = new ComputedReport.CourseComputed(
                "item-1", "숲길명상", 2, 0, FourAxisDelta.of(null, null, null, null, null, null, null, null),
                "INCOMPLETE");
        ComputedReport report = new ComputedReport("trip-1", "user-1", "제목", null, null, null, null,
                null, List.of(course), null, false);

        Set<String> numbers = report.allowedNumbers();

        assertThat(numbers).contains("2", "1");
    }

    @Test
    void 기록이_없으면_숫자를_만들지_않는다() {
        ComputedReport report = new ComputedReport("trip-1", "user-1", "제목", null, null, null, null,
                null, List.of(), null, false);

        // courses.size()=0 은 항상 포함되지만, 그 외 조작 가능한 점수는 없어야 한다.
        assertThat(report.allowedNumbers()).containsExactly("0");
    }
}
