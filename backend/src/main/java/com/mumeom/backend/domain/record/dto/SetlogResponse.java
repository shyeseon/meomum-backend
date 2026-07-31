package com.mumeom.backend.domain.record.dto;

import com.mumeom.backend.domain.record.entity.Setlog;

import java.time.LocalDate;

public record SetlogResponse(
        String setlogId,
        LocalDate logDate,
        String title,
        String locationName,
        String mainEmotion,
        String memo
) {
    public static SetlogResponse from(Setlog entity) {
        return new SetlogResponse(entity.getSetlogId(), entity.getLogDate(), entity.getTitle(),
                entity.getLocationName(), entity.getMainEmotion(), entity.getMemo());
    }
}
