package com.mumeom.backend.domain.report.domain;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * LLM 호출이 3회 실패했거나 응답에 서버가 주지 않은 숫자가 섞였을 때 쓰는 규칙 기반 템플릿(FALLBACK).
 * 여기서 언급하는 모든 숫자는 {@link ComputedReport}에서 그대로 가져온 값이라 안전장치 검증을 항상 통과한다.
 */
public final class FallbackReportTemplate {

    private static final Map<String, String> WELLNESS_TYPE_LABEL = Map.of(
            "FOREST", "조용한 자연 속에서 회복하는 유형",
            "WATER", "물의 흐름 속에서 긴장을 씻어내는 유형",
            "INNER", "명상과 한방으로 내면을 다스리는 유형",
            "ACTIVITY", "몸을 움직이며 활력을 채우는 유형");

    private FallbackReportTemplate() {
    }

    public static ReportNarrative generate(ComputedReport report) {
        String headline = "이번 여행의 회복 기록이 준비됐어요.";
        String bestMoment = bestMoment(report);
        String typeInsight = typeInsight(report);
        String healingSummary = healingSummary(report);
        String nextSuggestion = "다음 여행에서도 지금처럼 몸과 마음을 살피는 시간을 가져보세요.";
        return new ReportNarrative(headline, bestMoment, typeInsight, healingSummary, nextSuggestion);
    }

    private static String bestMoment(ComputedReport report) {
        Optional<ComputedReport.CourseComputed> best = report.courses().stream()
                .filter(c -> c.delta() != null && c.delta().isComplete())
                .max(Comparator.comparingInt(c -> totalDelta(c.delta())));
        if (best.isEmpty()) {
            return "이번 여행에서 기록을 남겨줘서 고마워요.";
        }
        ComputedReport.CourseComputed course = best.get();
        return "\"" + course.title() + "\"에서 가장 뚜렷한 변화가 있었어요.";
    }

    private static String typeInsight(ComputedReport report) {
        // Map.of()는 null 키를 허용하지 않아 get(null)이 NPE를 던진다 — wellnessType 미확정 여행이 있으므로 먼저 방어한다.
        String label = report.wellnessType() == null ? null : WELLNESS_TYPE_LABEL.get(report.wellnessType());
        if (label == null) {
            return "이번 여행에서 나만의 회복 방식을 하나 더 알게 됐어요.";
        }
        return "당신은 " + label + "예요.";
    }

    private static String healingSummary(ComputedReport report) {
        FourAxisDelta delta = report.tripDelta();
        if (delta == null || !delta.isComplete()) {
            List<ComputedReport.CourseComputed> completed = report.courses().stream()
                    .filter(c -> c.delta() != null && c.delta().isComplete())
                    .toList();
            if (completed.isEmpty()) {
                return "이번엔 비교할 기록이 부족했어요. 다음 여행에서 전/후 기록을 남기면 더 자세한 변화를 볼 수 있어요.";
            }
            return "일부 코스에서 회복 기록을 확인할 수 있었어요. 여행 전체 기록이 더해지면 흐름을 온전히 볼 수 있어요.";
        }
        return String.format(
                "이완감 %s, 평온감 %s, 활력 %s, 회복감 %s의 변화가 있었어요.",
                formatDelta(delta.bodyRelaxation()), formatDelta(delta.mentalCalm()),
                formatDelta(delta.vitality()), formatDelta(delta.recoverySense()));
    }

    private static String formatDelta(ScoreDelta score) {
        short d = score.delta();
        return (d >= 0 ? "+" : "") + d;
    }

    private static int totalDelta(FourAxisDelta delta) {
        return delta.bodyRelaxation().delta() + delta.mentalCalm().delta()
                + delta.vitality().delta() + delta.recoverySense().delta();
    }
}
