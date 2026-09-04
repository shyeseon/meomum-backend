package com.mumeom.backend.domain.feed.dto;

import com.mumeom.backend.domain.trip.entity.TripItineraryItem;

/**
 * 피드에 노출할 방문지 한 곳. title_snapshot/facility_name_snapshot 등 원본이 바뀌거나 지워져도
 * 그대로 남는 스냅샷 필드만 옮긴다 — memo, 정확한 좌표, user_id는 절대 포함하지 않는다.
 */
public record FeedTripStopResponse(
        String itemType,
        int dayNo,
        String titleSnapshot,
        String facilityNameSnapshot,
        String wellnessTypeSnapshot
) {
    public static FeedTripStopResponse from(TripItineraryItem item) {
        return new FeedTripStopResponse(item.getItemType(), item.getDayNo(), item.getTitleSnapshot(),
                item.getFacilityNameSnapshot(), item.getWellnessTypeSnapshot());
    }
}
