package com.mumeom.backend.domain.record.dto;

import com.mumeom.backend.domain.record.entity.TripRecord;

public record TripRecordResponse(
        String tripRecordId,
        String recordPhase,
        Short scoreBodyRelaxation,
        Short scoreMentalCalm,
        Short scoreVitality,
        Short scoreRecoverySense,
        String memo
) {
    public static TripRecordResponse from(TripRecord entity) {
        return new TripRecordResponse(entity.getTripRecordId(), entity.getRecordPhase(),
                entity.getScoreBodyRelaxation(), entity.getScoreMentalCalm(), entity.getScoreVitality(),
                entity.getScoreRecoverySense(), entity.getMemo());
    }
}
