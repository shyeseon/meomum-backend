package com.mumeom.backend.domain.record.dto;

import com.mumeom.backend.domain.record.entity.CourseRecord;

public record CourseRecordResponse(
        String courseRecordId,
        String itineraryItemId,
        String recordPhase,
        Short scoreBodyRelaxation,
        Short scoreMentalCalm,
        Short scoreVitality,
        Short scoreRecoverySense,
        String memo
) {
    public static CourseRecordResponse from(CourseRecord entity) {
        return new CourseRecordResponse(entity.getCourseRecordId(), entity.getItineraryItemId(), entity.getRecordPhase(),
                entity.getScoreBodyRelaxation(), entity.getScoreMentalCalm(), entity.getScoreVitality(),
                entity.getScoreRecoverySense(), entity.getMemo());
    }
}
