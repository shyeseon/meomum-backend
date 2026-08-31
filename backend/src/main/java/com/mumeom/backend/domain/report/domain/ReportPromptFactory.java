package com.mumeom.backend.domain.report.domain;

import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;

/**
 * LLM 프롬프트 생성. BACKEND.md 3.6절의 제약을 시스템 프롬프트에 강제로 명시한다.
 * 순수 문자열 조립만 하는 무상태 유틸리티라 Spring 빈으로 만들지 않는다.
 */
public final class ReportPromptFactory {

    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("M월 d일");

    private static final Map<String, String> WELLNESS_TYPE_LABEL = Map.of(
            "FOREST", "숲에 머무는 사람",
            "WATER", "물에 흐르는 사람",
            "INNER", "내면에 머무는 사람",
            "ACTIVITY", "활동으로 채우는 사람");

    private ReportPromptFactory() {
    }

    public static String systemPrompt() {
        return """
                당신은 웰니스 여행 앱 '머뭄'의 회복 리포트 작성자다.
                사용자가 여행 전후로 스스로 기록한 회복 상태 수치를 바탕으로 따뜻한 한국어 문장을 짓는다.

                절대 규칙:
                1. 의료적 진단·치료·처방을 암시하는 표현을 쓰지 않는다. "진단", "치료 효과", "증상" 같은 단어는 금지다.
                2. 사용자 메시지에 제공된 숫자 외의 수치를 새로 만들어내지 않는다. 점수·변화량을 추측하거나 반올림해 다른 값으로 바꾸지 않는다.
                3. 여행 전 기대 설문과 여행 후 경험 설문은 문항이 서로 달라 뺄셈으로 비교할 수 없다. 두 설문 점수를 비교하거나 차이를 언급하지 않는다.
                4. 점수가 낮아졌거나 기대에 못 미쳐도 사용자를 탓하지 않는다.
                   나쁜 예: "회복이 충분하지 않았네요"
                   좋은 예: "이번엔 몸이 더 쉬어야 했나 봐요"
                5. 반드시 아래 JSON 스키마 그대로, 다른 텍스트나 마크다운 코드펜스 없이 순수 JSON 객체만 응답한다.

                {
                  "headline": "리포트 첫 문장 (한 줄, 이번 여행을 요약)",
                  "bestMoment": "가장 변화가 컸던 코스나 순간에 대한 한두 문장",
                  "typeInsight": "사용자의 웰니스 유형에 대한 한두 문장",
                  "healingSummary": "여행 전체의 회복 흐름을 담은 두세 문장",
                  "nextSuggestion": "다음 여행을 위한 부드러운 제안 한 문장"
                }
                """;
    }

    public static String userPrompt(ComputedReport report) {
        StringBuilder sb = new StringBuilder();
        sb.append("[여행 정보]\n");
        sb.append("제목: ").append(nullSafe(report.tripTitle())).append('\n');
        if (report.regionName() != null) {
            sb.append("지역: ").append(report.regionName()).append('\n');
        }
        if (report.startDate() != null && report.endDate() != null) {
            sb.append("기간: ").append(report.startDate().format(DATE_FORMAT))
                    .append(" ~ ").append(report.endDate().format(DATE_FORMAT)).append('\n');
        }
        // Map.of()는 null 키를 허용하지 않아 get(null)이 NPE를 던진다 — wellnessType 미확정 여행이 있으므로 먼저 방어한다.
        String typeLabel = report.wellnessType() == null ? null : WELLNESS_TYPE_LABEL.get(report.wellnessType());
        if (typeLabel != null) {
            sb.append("웰니스 유형: ").append(typeLabel).append('\n');
        }

        sb.append("\n[여행 전체 전/후 변화 (0~100점 척도, 동일 문항 반복 측정)]\n");
        appendDelta(sb, report.tripDelta());

        sb.append("\n[코스별 전/후 변화]\n");
        List<ComputedReport.CourseComputed> courses = report.courses();
        if (courses.isEmpty()) {
            sb.append("기록된 코스가 없음\n");
        }
        for (ComputedReport.CourseComputed course : courses) {
            sb.append("- ").append(course.title()).append(" (").append(course.dayNo()).append("일차): ");
            if ("INCOMPLETE".equals(course.comparisonStatus())) {
                sb.append("전/후 기록이 모두 없어 비교 불가\n");
            } else {
                sb.append('\n');
                appendDelta(sb, course.delta());
            }
        }

        sb.append("\n[회복 경험 설문 — 전/후 문항이 다르므로 절대 비교하지 말 것]\n");
        ComputedReport.SurveyComputed survey = report.survey();
        if (survey == null) {
            sb.append("응답 없음\n");
        } else {
            appendScore(sb, "여행 전 기대 회복", survey.anticipationScore());
            appendScore(sb, "여행 후 몰입 회복", survey.immersionScore());
            appendScore(sb, "여행 후 교류 회복", survey.socialScore());
            appendScore(sb, "여행 후 회상 회복", survey.reminiscenceScore());
            appendScore(sb, "여행 후 전반 만족도", survey.postOverallScore());
        }

        sb.append("\n위 수치만 사용해 시스템 프롬프트의 JSON 스키마로 응답하라.");
        return sb.toString();
    }

    private static void appendDelta(StringBuilder sb, FourAxisDelta delta) {
        if (delta == null) {
            sb.append("기록 없음\n");
            return;
        }
        appendAxis(sb, "이완감", delta.bodyRelaxation());
        appendAxis(sb, "평온감", delta.mentalCalm());
        appendAxis(sb, "활력", delta.vitality());
        appendAxis(sb, "회복감", delta.recoverySense());
    }

    private static void appendAxis(StringBuilder sb, String label, ScoreDelta score) {
        if (score == null || !score.isComplete()) {
            sb.append("  ").append(label).append(": 기록 부족\n");
            return;
        }
        sb.append("  ").append(label).append(": ").append(score.before()).append(" → ").append(score.after())
                .append(" (").append(score.delta() >= 0 ? "+" : "").append(score.delta()).append(")\n");
    }

    private static void appendScore(StringBuilder sb, String label, java.math.BigDecimal value) {
        if (value == null) {
            return;
        }
        sb.append(label).append(": ").append(value.stripTrailingZeros().toPlainString()).append("점\n");
    }

    private static String nullSafe(String value) {
        return value == null ? "제목 없음" : value;
    }
}
