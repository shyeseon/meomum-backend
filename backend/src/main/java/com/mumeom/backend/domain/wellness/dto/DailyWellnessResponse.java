package com.mumeom.backend.domain.wellness.dto;

import com.mumeom.backend.domain.wellness.entity.DailyWellness;

import java.time.LocalDate;

public record DailyWellnessResponse(
        LocalDate recordDate,
        short scoreBodyRelaxation,
        short scoreMentalCalm,
        short scoreVitality,
        short scoreRecoverySense,
        String mainEmotion,
        String memo
) {
    public static DailyWellnessResponse from(DailyWellness entity) {
        return new DailyWellnessResponse(
                entity.getRecordDate(), entity.getScoreBodyRelaxation(), entity.getScoreMentalCalm(),
                entity.getScoreVitality(), entity.getScoreRecoverySense(), entity.getMainEmotion(), entity.getMemo());
    }
}
