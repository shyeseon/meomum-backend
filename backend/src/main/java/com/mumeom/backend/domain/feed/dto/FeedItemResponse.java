package com.mumeom.backend.domain.feed.dto;

import com.mumeom.backend.domain.feed.entity.SharedRecord;

/** 사진·실명·일 단위 날짜·user_id는 절대 포함하지 않는다. */
public record FeedItemResponse(
        String shareId,
        String wellnessTypeSnapshot,
        Short deltaBodyRelaxation,
        Short deltaMentalCalm,
        Short deltaVitality,
        Short deltaRecoverySense,
        String reviewText,
        String visitedYm
) {
    public static FeedItemResponse from(SharedRecord entity) {
        return new FeedItemResponse(entity.getShareId(), entity.getWellnessTypeSnapshot(),
                entity.getDeltaBodyRelaxation(), entity.getDeltaMentalCalm(), entity.getDeltaVitality(),
                entity.getDeltaRecoverySense(), entity.getReviewText(), entity.getVisitedYm());
    }
}
