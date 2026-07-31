package com.mumeom.backend.domain.survey.entity;

import lombok.Getter;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * 여행 전(기대 4문항)과 여행 후(몰입·교류·회상 9문항)는 문항 자체가 다르다.
 * "여행 후 - 여행 전" 차이값은 절대 계산하지 않는다 — 네 차원을 병렬로만 표시한다.
 */
@Getter
public class TripSurveyResponse {

    private final String responseId;
    private final String userId;
    private final String tripId;
    private final String surveyId;
    private final String surveyPhase;
    private final String surveyVersion;
    private final String scoringVersion;
    private final BigDecimal anticipationScore;
    private final BigDecimal immersionScore;
    private final BigDecimal socialScore;
    private final BigDecimal reminiscenceScore;
    private final BigDecimal postOverallScore;
    private final BigDecimal fullProfileScore;
    private final String rawAnswersJson;
    private final Instant submittedAt;

    public TripSurveyResponse(String responseId, String userId, String tripId, String surveyId,
                               String surveyPhase, String surveyVersion, String scoringVersion,
                               BigDecimal anticipationScore, BigDecimal immersionScore, BigDecimal socialScore,
                               BigDecimal reminiscenceScore, BigDecimal postOverallScore,
                               BigDecimal fullProfileScore, String rawAnswersJson, Instant submittedAt) {
        this.responseId = responseId;
        this.userId = userId;
        this.tripId = tripId;
        this.surveyId = surveyId;
        this.surveyPhase = surveyPhase;
        this.surveyVersion = surveyVersion;
        this.scoringVersion = scoringVersion;
        this.anticipationScore = anticipationScore;
        this.immersionScore = immersionScore;
        this.socialScore = socialScore;
        this.reminiscenceScore = reminiscenceScore;
        this.postOverallScore = postOverallScore;
        this.fullProfileScore = fullProfileScore;
        this.rawAnswersJson = rawAnswersJson;
        this.submittedAt = submittedAt;
    }
}
