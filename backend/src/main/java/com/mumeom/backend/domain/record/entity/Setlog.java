package com.mumeom.backend.domain.record.entity;

import lombok.Getter;

import java.time.Instant;
import java.time.LocalDate;

@Getter
public class Setlog {

    private final String setlogId;
    private final String userId;
    private final String tripId;
    private final String itineraryItemId;
    private final LocalDate logDate;
    private final String title;
    private final String locationName;
    private final String mainEmotion;
    private final Short scoreBodyRelaxation;
    private final Short scoreMentalCalm;
    private final Short scoreVitality;
    private final Short scoreRecoverySense;
    /** 과거 기기 로컬 저장 방식의 흔적. 새로 저장되는 사진은 photoObjectKey를 쓴다. */
    private final String photoLocalKey;
    /** S3 오브젝트 키. 공개 URL은 응답 시점에 저장 서비스가 조립한다. */
    private final String photoObjectKey;
    private final String memo;
    private final Instant createdAt;

    public Setlog(String setlogId, String userId, String tripId, String itineraryItemId, LocalDate logDate,
                   String title, String locationName, String mainEmotion, Short scoreBodyRelaxation,
                   Short scoreMentalCalm, Short scoreVitality, Short scoreRecoverySense, String photoLocalKey,
                   String photoObjectKey, String memo, Instant createdAt) {
        this.setlogId = setlogId;
        this.userId = userId;
        this.tripId = tripId;
        this.itineraryItemId = itineraryItemId;
        this.logDate = logDate;
        this.title = title;
        this.locationName = locationName;
        this.mainEmotion = mainEmotion;
        this.scoreBodyRelaxation = scoreBodyRelaxation;
        this.scoreMentalCalm = scoreMentalCalm;
        this.scoreVitality = scoreVitality;
        this.scoreRecoverySense = scoreRecoverySense;
        this.photoLocalKey = photoLocalKey;
        this.photoObjectKey = photoObjectKey;
        this.memo = memo;
        this.createdAt = createdAt;
    }
}
