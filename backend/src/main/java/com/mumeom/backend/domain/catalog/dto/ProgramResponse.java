package com.mumeom.backend.domain.catalog.dto;

import com.mumeom.backend.domain.catalog.entity.Program;

public record ProgramResponse(
        String programId,
        String facilityId,
        String programName,
        String durationType,
        Integer durationMin,
        boolean needsReservation,
        String priceText,
        String difficulty
) {
    public static ProgramResponse from(Program program) {
        return new ProgramResponse(
                program.getProgramId(), program.getFacilityId(), program.getProgramName(),
                program.getDurationType(), program.getDurationMin(), program.isNeedsReservation(),
                program.getPriceText(), program.getDifficulty());
    }
}
