package com.mumeom.backend.domain.trip.dto;

import com.mumeom.backend.domain.trip.entity.TripItineraryItem;

import java.math.BigDecimal;
import java.time.LocalTime;

public record ItineraryItemResponse(
        String itineraryItemId,
        String itemType,
        int dayNo,
        LocalTime startTime,
        LocalTime endTime,
        String titleSnapshot,
        String addressSnapshot,
        String facilityNameSnapshot,
        String programId,
        String facilityId,
        /** 경도(longitude). TourAPI mapx 규격. 프론트 지오펜스(진입/이탈 감지)용. */
        BigDecimal mapX,
        /** 위도(latitude). TourAPI mapy 규격. */
        BigDecimal mapY
) {
    public static ItineraryItemResponse from(TripItineraryItem item) {
        return new ItineraryItemResponse(item.getItineraryItemId(), item.getItemType(), item.getDayNo(),
                item.getStartTime(), item.getEndTime(), item.getTitleSnapshot(), item.getAddressSnapshot(),
                item.getFacilityNameSnapshot(), item.getProgramId(), item.getFacilityId(),
                item.getMapX(), item.getMapY());
    }
}
