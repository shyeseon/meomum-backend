package com.mumeom.backend.domain.catalog.dto;

import com.mumeom.backend.domain.catalog.entity.Program;

public record ProgramDetailResponse(
        String programId,
        String facilityId,
        String programName,
        String durationType,
        Integer durationMin,
        boolean needsReservation,
        String priceText,
        String difficulty,
        String description
) {
    public static ProgramDetailResponse from(Program program) {
        return new ProgramDetailResponse(
                program.getProgramId(), program.getFacilityId(), program.getProgramName(),
                program.getDurationType(), program.getDurationMin(), program.isNeedsReservation(),
                program.getPriceText(), program.getDifficulty(), program.getDescription());
    }
}
