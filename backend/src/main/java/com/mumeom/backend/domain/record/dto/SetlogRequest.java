package com.mumeom.backend.domain.record.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

import java.util.List;

public record SetlogRequest(
        String tripId,
        String itineraryItemId,
        String title,
        String locationName,
        String mainEmotion,
        @Min(0) @Max(100) Short scoreBodyRelaxation,
        @Min(0) @Max(100) Short scoreMentalCalm,
        @Min(0) @Max(100) Short scoreVitality,
        @Min(0) @Max(100) Short scoreRecoverySense,
        String photoLocalKey,
        String memo,
        List<String> emotionTagCodes
) {
}
