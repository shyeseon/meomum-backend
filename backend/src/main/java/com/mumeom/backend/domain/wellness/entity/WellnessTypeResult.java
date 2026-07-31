package com.mumeom.backend.domain.wellness.entity;

import lombok.Getter;

import java.math.BigDecimal;
import java.time.Instant;

@Getter
public class WellnessTypeResult {

    private final String resultId;
    private final String userId;
    private final String surveyId;
    private final String wellnessType;
    private final BigDecimal scoreForest;
    private final BigDecimal scoreWater;
    private final BigDecimal scoreInner;
    private final BigDecimal scoreActivity;
    private final String rawAnswersJson;
    private final String scoreDetailsJson;
    private final String surveyVersion;
    private final String scoringVersion;
    private final boolean current;
    private final Instant calculatedAt;

    public WellnessTypeResult(String resultId, String userId, String surveyId, String wellnessType,
                               BigDecimal scoreForest, BigDecimal scoreWater, BigDecimal scoreInner,
                               BigDecimal scoreActivity, String rawAnswersJson, String scoreDetailsJson,
                               String surveyVersion, String scoringVersion, boolean current, Instant calculatedAt) {
        this.resultId = resultId;
        this.userId = userId;
        this.surveyId = surveyId;
        this.wellnessType = wellnessType;
        this.scoreForest = scoreForest;
        this.scoreWater = scoreWater;
        this.scoreInner = scoreInner;
        this.scoreActivity = scoreActivity;
        this.rawAnswersJson = rawAnswersJson;
        this.scoreDetailsJson = scoreDetailsJson;
        this.surveyVersion = surveyVersion;
        this.scoringVersion = scoringVersion;
        this.current = current;
        this.calculatedAt = calculatedAt;
    }
}
