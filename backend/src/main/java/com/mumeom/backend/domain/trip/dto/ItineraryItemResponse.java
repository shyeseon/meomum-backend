package com.mumeom.backend.domain.trip.dto;

import com.mumeom.backend.domain.trip.entity.TripItineraryItem;

import java.time.LocalTime;

public record ItineraryItemResponse(
        String itineraryItemId,
        String itemType,
        int dayNo,
        LocalTime startTime,
        LocalTime endTime,
        String titleSnapshot,
        String facilityNameSnapshot,
        String programId
) {
    public static ItineraryItemResponse from(TripItineraryItem item) {
        return new ItineraryItemResponse(item.getItineraryItemId(), item.getItemType(), item.getDayNo(),
                item.getStartTime(), item.getEndTime(), item.getTitleSnapshot(),
                item.getFacilityNameSnapshot(), item.getProgramId());
    }
}
