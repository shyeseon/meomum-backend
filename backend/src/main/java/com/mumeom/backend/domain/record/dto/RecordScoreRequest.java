package com.mumeom.backend.domain.record.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.util.List;

public record RecordScoreRequest(
        @NotBlank String recordPhase,
        @NotNull @Min(0) @Max(100) Short scoreBodyRelaxation,
        @NotNull @Min(0) @Max(100) Short scoreMentalCalm,
        @NotNull @Min(0) @Max(100) Short scoreVitality,
        @NotNull @Min(0) @Max(100) Short scoreRecoverySense,
        String photoLocalKey,
        String memo,
        List<String> emotionTagCodes
) {
}
