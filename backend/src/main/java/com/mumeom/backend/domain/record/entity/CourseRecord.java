package com.mumeom.backend.domain.record.entity;

import lombok.Getter;

import java.time.Instant;

/** 코스 전/후 4축 상태 기록. photoLocalKey는 기기 발급 UUID이며 사진 원본은 서버에 저장하지 않는다. */
@Getter
public class CourseRecord {

    private final String courseRecordId;
    private final String userId;
    private final String tripId;
    private final String itineraryItemId;
    private final String recordPhase;
    private final Short scoreBodyRelaxation;
    private final Short scoreMentalCalm;
    private final Short scoreVitality;
    private final Short scoreRecoverySense;
    private final String photoLocalKey;
    private final String memo;
    private final String surveyVersion;
    private final Instant recordedAt;

    public CourseRecord(String courseRecordId, String userId, String tripId, String itineraryItemId,
                         String recordPhase, Short scoreBodyRelaxation, Short scoreMentalCalm,
                         Short scoreVitality, Short scoreRecoverySense, String photoLocalKey, String memo,
                         String surveyVersion, Instant recordedAt) {
        this.courseRecordId = courseRecordId;
        this.userId = userId;
        this.tripId = tripId;
        this.itineraryItemId = itineraryItemId;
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
