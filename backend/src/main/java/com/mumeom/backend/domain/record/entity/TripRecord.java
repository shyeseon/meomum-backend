package com.mumeom.backend.domain.record.entity;

import lombok.Getter;

import java.time.Instant;

@Getter
public class TripRecord {

    private final String tripRecordId;
    private final String userId;
    private final String tripId;
    private final String recordPhase;
    private final Short scoreBodyRelaxation;
    private final Short scoreMentalCalm;
    private final Short scoreVitality;
    private final Short scoreRecoverySense;
    private final String photoLocalKey;
    private final String memo;
    private final String surveyVersion;
    private final Instant recordedAt;

    public TripRecord(String tripRecordId, String userId, String tripId, String recordPhase,
                       Short scoreBodyRelaxation, Short scoreMentalCalm, Short scoreVitality,
                       Short scoreRecoverySense, String photoLocalKey, String memo, String surveyVersion,
                       Instant recordedAt) {
        this.tripRecordId = tripRecordId;
        this.userId = userId;
        this.tripId = tripId;
        this.recordPhase = recordPhase;
        this.scoreBodyRelaxation = scoreBodyRelaxation;
        this.scoreMentalCalm = scoreMentalCalm;
        this.scoreVitality = scoreVitality;
        this.scoreRecoverySense = scoreRecoverySense;
        this.photoLocalKey = photoLocalKey;
        this.memo = memo;
        this.surveyVersion = surveyVersion;
        this.recordedAt = recordedAt;
    }
}
