package com.mumeom.backend.domain.feed.dto;

import com.mumeom.backend.domain.feed.entity.SharedRecordWithStops;

import java.util.List;

/**
 * 실명(이메일)·일 단위 날짜·user_id는 절대 포함하지 않는다. 닉네임은 표시용으로만 노출한다.
 * stops는 방문지 스냅샷만 담는다(FeedTripStopResponse 참고).
 * photoUrl은 공유자가 직접 만든 인생네컷 합성 이미지뿐이다 — 원본 낱장 사진은 서버에 없다. 없으면 null.
 */
public record FeedItemResponse(
        String shareId,
        String nickname,
        String wellnessTypeSnapshot,
        Short deltaBodyRelaxation,
        Short deltaMentalCalm,
        Short deltaVitality,
        Short deltaRecoverySense,
        String reviewText,
        String visitedYm,
        String photoUrl,
        List<FeedTripStopResponse> stops
) {
    public static FeedItemResponse from(SharedRecordWithStops entry) {
        var entity = entry.record();
        List<FeedTripStopResponse> stops = entry.stops().stream().map(FeedTripStopResponse::from).toList();
        return new FeedItemResponse(entity.getShareId(), entity.getNickname(), entity.getWellnessTypeSnapshot(),
                entity.getDeltaBodyRelaxation(), entity.getDeltaMentalCalm(), entity.getDeltaVitality(),
                entity.getDeltaRecoverySense(), entity.getReviewText(), entity.getVisitedYm(),
                entry.photoUrl(), stops);
    }
}
