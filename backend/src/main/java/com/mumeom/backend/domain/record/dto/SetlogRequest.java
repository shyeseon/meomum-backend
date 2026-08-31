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
        /** 과거 기기 로컬 저장 방식의 흔적. 새 저장 흐름은 photoObjectKey를 쓴다. */
        String photoLocalKey,
        /** /api/setlogs/photo-upload-url로 발급받은 presigned URL에 업로드한 뒤 돌려주는 S3 오브젝트 키. */
        String photoObjectKey,
        String memo,
        List<String> emotionTagCodes
) {
}
