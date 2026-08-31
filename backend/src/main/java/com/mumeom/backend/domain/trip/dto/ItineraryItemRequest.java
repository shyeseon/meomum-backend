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
        BigDecimal mapY
) {
}
