package com.mumeom.backend.domain.report.domain;

import java.util.Set;

/**
 * 코스/여행 전후 동일 축의 점수 쌍과 변화량.
 * 델타 계산은 전/후가 같은 문항을 반복 측정했을 때만 의미가 있다 (course_records, trip_records).
 * 여행 전/후 회복 경험 설문(trip_survey_responses)은 문항 자체가 다르므로 이 타입으로 다루지 않는다.
 */
public record ScoreDelta(Short before, Short after, Short delta) {

    public static ScoreDelta of(Short before, Short after) {
        if (before == null || after == null) {
            return new ScoreDelta(before, after, null);
        }
        return new ScoreDelta(before, after, (short) (after - before));
    }

    public boolean isComplete() {
        return before != null && after != null;
    }

    /** LLM 응답이 언급해도 되는 숫자 집합에 이 축의 값들을 더한다. */
    void collectNumbers(Set<String> numbers) {
        if (before != null) {
            numbers.add(String.valueOf(before));
        }
        if (after != null) {
            numbers.add(String.valueOf(after));
        }
        if (delta != null) {
            numbers.add(String.valueOf(delta));
            numbers.add(String.valueOf(Math.abs(delta)));
        }
    }
}
