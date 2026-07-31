package com.mumeom.backend.domain.feed.entity;

import lombok.Getter;

import java.time.Instant;

/**
 * 노출: 유형 스냅샷·4축 변화량·후기 텍스트·방문 월. 사진·실명·일 단위 날짜·user_id는 응답에 포함하지 않는다.
 * SHARE 동의가 유효할 때만 공개되며, 동의 철회 시 HIDDEN_BY_CONSENT로 전환되고 재동의해도 자동 복구하지 않는다.
 */
@Getter
public class SharedRecord {

    private final String shareId;
    private final String userId;
    private final String tripId;
    private final String facilityId;
    private final String wellnessTypeSnapshot;
    private final Short deltaBodyRelaxation;
    private final Short deltaMentalCalm;
    private final Short deltaVitality;
    private final Short deltaRecoverySense;
    private final String reviewText;
    private final String visitedYm;
    private final String status;
    private final String piiCheckStatus;
    private final Instant createdAt;

    public SharedRecord(String shareId, String userId, String tripId, String facilityId,
                         String wellnessTypeSnapshot, Short deltaBodyRelaxation, Short deltaMentalCalm,
                         Short deltaVitality, Short deltaRecoverySense, String reviewText, String visitedYm,
                         String status, String piiCheckStatus, Instant createdAt) {
        this.shareId = shareId;
        this.userId = userId;
        this.tripId = tripId;
        this.facilityId = facilityId;
        this.wellnessTypeSnapshot = wellnessTypeSnapshot;
        this.deltaBodyRelaxation = deltaBodyRelaxation;
        this.deltaMentalCalm = deltaMentalCalm;
        this.deltaVitality = deltaVitality;
        this.deltaRecoverySense = deltaRecoverySense;
        this.reviewText = reviewText;
        this.visitedYm = visitedYm;
        this.status = status;
        this.piiCheckStatus = piiCheckStatus;
        this.createdAt = createdAt;
    }
}
