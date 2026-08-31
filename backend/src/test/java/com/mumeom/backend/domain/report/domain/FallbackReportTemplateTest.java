package com.mumeom.backend.domain.report.domain;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * LLM 3회 실패 시 쓰는 규칙 기반 폴백. 여기서 언급하는 숫자는 모두 ComputedReport에서 그대로 가져오므로
 * ReportJsonValidator의 안전장치를 항상 통과해야 한다.
 */
class FallbackReportTemplateTest {

    @Test
    void 완전한_데이터면_4축_변화량을_문장으로_담는다() {
        FourAxisDelta tripDelta = FourAxisDelta.of(
                (short) 40, (short) 60, (short) 50, (short) 55, (short) 30, (short) 45, (short) 35, (short) 50);
        ComputedReport report = report(tripDelta, List.of(course("숲길명상", 1, tripDelta, "COMPLETE")), "FOREST");

        ReportNarrative narrative = FallbackReportTemplate.generate(report);

        assertThat(narrative.healingSummary())
                .contains("이완감 +20").contains("평온감 +5").contains("활력 +15").contains("회복감 +15");
        assertThat(narrative.typeInsight()).contains("조용한 자연 속에서 회복하는 유형");
        assertThat(narrative.bestMoment()).contains("숲길명상");
        assertThat(narrative.hasAllFields()).isTrue();
    }

    @Test
    void 여행_전체_기록이_없으면_코스_기록으로_대체한다() {
        FourAxisDelta courseDelta = FourAxisDelta.of(
                (short) 40, (short) 60, (short) 50, (short) 55, (short) 30, (short) 45, (short) 35, (short) 50);
        ComputedReport report = report(null, List.of(course("숲길명상", 1, courseDelta, "COMPLETE")), "FOREST");

        ReportNarrative narrative = FallbackReportTemplate.generate(report);

        assertThat(narrative.healingSummary()).contains("일부 코스");
    }

    @Test
    void 비교할_기록이_전혀_없으면_기록_부족_문구를_쓴다() {
        FourAxisDelta incomplete = FourAxisDelta.of(null, null, null, null, null, null, null, null);
        ComputedReport report = report(null, List.of(course("숲길명상", 1, incomplete, "INCOMPLETE")), "FOREST");

        ReportNarrative narrative = FallbackReportTemplate.generate(report);

        assertThat(narrative.healingSummary()).contains("비교할 기록이 부족");
        assertThat(narrative.bestMoment()).contains("기록을 남겨줘서 고마워요");
    }

    @Test
    void 유형정보가_없으면_일반_문구를_쓴다() {
        ComputedReport report = report(null, List.of(), null);

        ReportNarrative narrative = FallbackReportTemplate.generate(report);

        assertThat(narrative.typeInsight()).contains("나만의 회복 방식");
    }

    private static ComputedReport.CourseComputed course(String title, int dayNo, FourAxisDelta delta,
                                                          String comparisonStatus) {
        return new ComputedReport.CourseComputed("item-" + title, title, dayNo, 0, delta, comparisonStatus);
    }

    private static ComputedReport report(FourAxisDelta tripDelta, List<ComputedReport.CourseComputed> courses,
                                          String wellnessType) {
        return new ComputedReport("trip-1", "user-1", "축령산 숲치유", "경기", LocalDate.of(2026, 6, 13),
                LocalDate.of(2026, 6, 14), wellnessType, tripDelta, courses, null, false);
    }
}
