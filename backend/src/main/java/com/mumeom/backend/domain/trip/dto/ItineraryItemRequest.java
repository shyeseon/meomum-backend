package com.mumeom.backend.domain.trip.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.LocalTime;

public record ItineraryItemRequest(
        @NotBlank String itemType,
        @NotNull @Min(1) Integer dayNo,
        LocalTime startTime,
        LocalTime endTime,
        @NotBlank String titleSnapshot,
        String programId,
        String facilityId,
        String memo,
        // 주변 맛집/관광지(TourAPI)를 담을 때만 채워짐 — facilityId가 없으므로 스냅샷으로 위치를 보존한다.
        String addressSnapshot,
        BigDecimal mapX,
        BigDecimal mapY,
        // "이 시간에 추가하기"/"프로그램 추가"처럼 특정 시설 카드에서 담을 때 채워짐 — 그 시설의
        // 같은 Day 마지막 항목 바로 다음 자리에 끼워 넣는다. 없으면 기존처럼 맨 뒤에 붙는다.
        String afterFacilityId
) {
}
