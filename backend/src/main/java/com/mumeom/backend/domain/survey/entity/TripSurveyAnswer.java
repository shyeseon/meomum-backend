package com.mumeom.backend.domain.survey.entity;

import lombok.Getter;

import java.time.Instant;

@Getter
public class TripSurveyAnswer {

    private final String answerId;
    private final String responseId;
    private final String userId;
    private final String tripId;
    private final String questionCode;
    private final String dimensionCode;
    private final short answerValue;
    private final String surveyVersion;
    private final Instant answeredAt;

    public TripSurveyAnswer(String answerId, String responseId, String userId, String tripId,
                             String questionCode, String dimensionCode, short answerValue,
                             String surveyVersion, Instant answeredAt) {
        this.answerId = answerId;
        this.responseId = responseId;
        this.userId = userId;
        this.tripId = tripId;
        this.questionCode = questionCode;
        this.dimensionCode = dimensionCode;
        this.answerValue = answerValue;
        this.surveyVersion = surveyVersion;
        this.answeredAt = answeredAt;
    }
}
