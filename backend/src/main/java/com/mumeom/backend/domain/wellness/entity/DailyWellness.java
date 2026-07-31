package com.mumeom.backend.domain.wellness.entity;

import lombok.Getter;

import java.time.Instant;
import java.time.LocalDate;

@Getter
public class DailyWellness {

    private final String dailyId;
    private final String userId;
    private final LocalDate recordDate;
    private final short scoreBodyRelaxation;
    private final short scoreMentalCalm;
    private final short scoreVitality;
    private final short scoreRecoverySense;
    private final String mainEmotion;
    private final String memo;
    private final String surveyVersion;
    private final Instant createdAt;
    private final Instant updatedAt;

    public DailyWellness(String dailyId, String userId, LocalDate recordDate, short scoreBodyRelaxation,
                          short scoreMentalCalm, short scoreVitality, short scoreRecoverySense,
                          String mainEmotion, String memo, String surveyVersion,
                          Instant createdAt, Instant updatedAt) {
        this.dailyId = dailyId;
        this.userId = userId;
        this.recordDate = recordDate;
        this.scoreBodyRelaxation = scoreBodyRelaxation;
        this.scoreMentalCalm = scoreMentalCalm;
        this.scoreVitality = scoreVitality;
        this.scoreRecoverySense = scoreRecoverySense;
        this.mainEmotion = mainEmotion;
        this.memo = memo;
        this.surveyVersion = surveyVersion;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }
}
