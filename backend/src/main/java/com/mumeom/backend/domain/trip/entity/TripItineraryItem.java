package com.mumeom.backend.domain.trip.entity;

import lombok.Getter;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalTime;

/**
 * 웰니스 코스와 식당·관광지 등을 하나의 타임라인으로 관리한다. 측정은 item_type=PROGRAM에만 붙는다.
 * title_snapshot 등은 원본 프로그램·장소가 바뀌거나 삭제돼도 표시를 보존하기 위한 스냅샷이다.
 */
@Getter
public class TripItineraryItem {

    private final String itineraryItemId;
    private final String tripId;
    private final String userId;
    private final String itemType;
    private final int dayNo;
    private final LocalTime startTime;
    private final LocalTime endTime;
    private final int displayOrder;
    private final String titleSnapshot;
    private final String addressSnapshot;
    private final String facilityNameSnapshot;
    private final String wellnessTypeSnapshot;
    private final String programId;
    private final String facilityId;
    private final BigDecimal mapX;
    private final BigDecimal mapY;
    private final String memo;
    private final Instant createdAt;

    public TripItineraryItem(String itineraryItemId, String tripId, String userId, String itemType, int dayNo,
                              LocalTime startTime, LocalTime endTime, int displayOrder, String titleSnapshot,
                              String addressSnapshot, String facilityNameSnapshot, String wellnessTypeSnapshot,
                              String programId, String facilityId, BigDecimal mapX, BigDecimal mapY,
                              String memo, Instant createdAt) {
        this.itineraryItemId = itineraryItemId;
        this.tripId = tripId;
        this.userId = userId;
        this.itemType = itemType;
        this.dayNo = dayNo;
        this.startTime = startTime;
        this.endTime = endTime;
        this.displayOrder = displayOrder;
        this.titleSnapshot = titleSnapshot;
        this.addressSnapshot = addressSnapshot;
        this.facilityNameSnapshot = facilityNameSnapshot;
        this.wellnessTypeSnapshot = wellnessTypeSnapshot;
        this.programId = programId;
        this.facilityId = facilityId;
        this.mapX = mapX;
        this.mapY = mapY;
        this.memo = memo;
        this.createdAt = createdAt;
    }
}
