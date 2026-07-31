package com.mumeom.backend.domain.trip.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.LocalTime;

public record ItineraryItemRequest(
        @NotBlank String itemType,
        @NotNull @Min(1) Integer dayNo,
        LocalTime startTime,
        LocalTime endTime,
        @NotBlank String titleSnapshot,
        String programId,
        String facilityId,
        String memo
) {
}
