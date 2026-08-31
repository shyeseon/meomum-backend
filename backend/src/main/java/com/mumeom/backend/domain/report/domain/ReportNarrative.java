package com.mumeom.backend.domain.report.domain;

/**
 * LLM(또는 규칙 기반 폴백)이 생성한 리포트 문장 5종.
 * 서버가 계산한 수치는 여기 들어오지 않는다 — 역할 분리(BACKEND.md 3.6절): 서버 → computed_json, LLM → report_json.
 */
public record ReportNarrative(String headline, String bestMoment, String typeInsight,
                               String healingSummary, String nextSuggestion) {

    /** 다섯 카드 중 하나라도 비어 있으면 화면에서 해당 카드를 생략해야 하므로(PARTIAL) false를 반환한다. */
    public boolean hasAllFields() {
        return isPresent(headline) && isPresent(bestMoment) && isPresent(typeInsight)
                && isPresent(healingSummary) && isPresent(nextSuggestion);
    }

    private static boolean isPresent(String value) {
        return value != null && !value.isBlank();
    }
}
