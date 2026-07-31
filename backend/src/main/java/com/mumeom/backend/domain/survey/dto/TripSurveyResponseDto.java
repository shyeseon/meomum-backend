package com.mumeom.backend.domain.survey.dto;

import com.mumeom.backend.domain.survey.entity.TripSurveyResponse;

import java.math.BigDecimal;

/** 전/후 문항이 달라 차이값은 계산하지 않는다. 네 차원을 병렬로만 노출한다. */
public record TripSurveyResponseDto(
        String surveyPhase,
        BigDecimal anticipationScore,
        BigDecimal immersionScore,
        BigDecimal socialScore,
        BigDecimal reminiscenceScore
) {
    public static TripSurveyResponseDto from(TripSurveyResponse entity) {
        return new TripSurveyResponseDto(entity.getSurveyPhase(), entity.getAnticipationScore(),
                entity.getImmersionScore(), entity.getSocialScore(), entity.getReminiscenceScore());
    }
}
