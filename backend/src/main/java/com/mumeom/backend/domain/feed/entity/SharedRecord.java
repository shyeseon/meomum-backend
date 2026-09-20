package com.mumeom.backend.domain.feed.entity;

import lombok.Getter;

import java.time.Instant;

/**
 * 노출: 닉네임·유형 스냅샷·4축 변화량·후기 텍스트·방문 월·인생네컷 합성 이미지(공유자가 직접 만든 것만).
 * 실명(이메일)·일 단위 날짜·user_id·원본 낱장 사진은 응답에 포함하지 않는다.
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
    // 피드 조회 시에만 users JOIN으로 채워지는 표시용 닉네임. shared_records 컬럼이 아니라 INSERT 대상이 아니다.
    private final String nickname;

    public SharedRecord(String shareId, String userId, String tripId, String facilityId,
                         String wellnessTypeSnapshot, Short deltaBodyRelaxation, Short deltaMentalCalm,
                         Short deltaVitality, Short deltaRecoverySense, String reviewText, String visitedYm,
                         String status, String piiCheckStatus, Instant createdAt) {
        this(shareId, userId, tripId, facilityId, wellnessTypeSnapshot, deltaBodyRelaxation, deltaMentalCalm,
                deltaVitality, deltaRecoverySense, reviewText, visitedYm, status, piiCheckStatus, createdAt, null);
    }

    public SharedRecord(String shareId, String userId, String tripId, String facilityId,
                         String wellnessTypeSnapshot, Short deltaBodyRelaxation, Short deltaMentalCalm,
                         Short deltaVitality, Short deltaRecoverySense, String reviewText, String visitedYm,
                         String status, String piiCheckStatus, Instant createdAt, String nickname) {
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
        this.nickname = nickname;
    }
}
