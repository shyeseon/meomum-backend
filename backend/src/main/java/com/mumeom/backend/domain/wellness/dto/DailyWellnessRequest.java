package com.mumeom.backend.domain.wellness.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record DailyWellnessRequest(
        @NotNull @Min(0) @Max(100) Short scoreBodyRelaxation,
        @NotNull @Min(0) @Max(100) Short scoreMentalCalm,
        @NotNull @Min(0) @Max(100) Short scoreVitality,
        @NotNull @Min(0) @Max(100) Short scoreRecoverySense,
        String mainEmotion,
        String memo
) {
}
