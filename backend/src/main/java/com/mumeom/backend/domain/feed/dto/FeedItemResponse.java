package com.mumeom.backend.domain.feed.dto;

import com.mumeom.backend.domain.feed.entity.SharedRecordWithStops;

import java.util.List;

/** 사진·실명·일 단위 날짜·user_id는 절대 포함하지 않는다. stops는 방문지 스냅샷만 담는다(FeedTripStopResponse 참고). */
public record FeedItemResponse(
        String shareId,
        String wellnessTypeSnapshot,
        Short deltaBodyRelaxation,
        Short deltaMentalCalm,
        Short deltaVitality,
        Short deltaRecoverySense,
        String reviewText,
        String visitedYm,
        List<FeedTripStopResponse> stops
) {
    public static FeedItemResponse from(SharedRecordWithStops entry) {
        var entity = entry.record();
        List<FeedTripStopResponse> stops = entry.stops().stream().map(FeedTripStopResponse::from).toList();
        return new FeedItemResponse(entity.getShareId(), entity.getWellnessTypeSnapshot(),
                entity.getDeltaBodyRelaxation(), entity.getDeltaMentalCalm(), entity.getDeltaVitality(),
                entity.getDeltaRecoverySense(), entity.getReviewText(), entity.getVisitedYm(), stops);
    }
}
