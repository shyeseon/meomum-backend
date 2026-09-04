package com.mumeom.backend.domain.feed.dto;

import com.mumeom.backend.domain.feed.entity.SharedRecordWithStops;

import java.util.List;

/** 사진·실명·일 단위 날짜·user_id는 절대 포함하지 않는다. */
public record WeeklyBestResponse(
        String shareId,
        String wellnessTypeSnapshot,
        String bestAxisLabel,
        short bestDeltaValue,
        String reviewText,
        String visitedYm,
        List<FeedTripStopResponse> stops
) {
    public static WeeklyBestResponse from(SharedRecordWithStops entry) {
        var entity = entry.record();
        String label = "몸";
        short best = orMin(entity.getDeltaBodyRelaxation());

        if (orMin(entity.getDeltaMentalCalm()) > best) {
            best = orMin(entity.getDeltaMentalCalm());
            label = "마음";
        }
        if (orMin(entity.getDeltaVitality()) > best) {
            best = orMin(entity.getDeltaVitality());
            label = "활력";
        }
        if (orMin(entity.getDeltaRecoverySense()) > best) {
            best = orMin(entity.getDeltaRecoverySense());
            label = "회복";
        }

        List<FeedTripStopResponse> stops = entry.stops().stream().map(FeedTripStopResponse::from).toList();
        return new WeeklyBestResponse(entity.getShareId(), entity.getWellnessTypeSnapshot(), label, best,
                entity.getReviewText(), entity.getVisitedYm(), stops);
    }

    private static short orMin(Short value) {
        return value == null ? Short.MIN_VALUE : value;
    }
}
