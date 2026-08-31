package com.mumeom.backend.domain.record.dto;

import com.mumeom.backend.domain.record.entity.Setlog;

import java.time.LocalDate;

public record SetlogResponse(
        String setlogId,
        String tripId,
        LocalDate logDate,
        String title,
        String locationName,
        String mainEmotion,
        /** 과거 기기 로컬 저장 방식의 흔적. photoUrl이 없을 때만 폴백으로 참고한다. */
        String photoLocalKey,
        String photoObjectKey,
        /** photoObjectKey로 조립한, 바로 <img src>에 쓸 수 있는 S3 공개 URL. */
        String photoUrl,
        String memo
) {
    public static SetlogResponse from(Setlog entity, String photoUrl) {
        return new SetlogResponse(entity.getSetlogId(), entity.getTripId(), entity.getLogDate(), entity.getTitle(),
                entity.getLocationName(), entity.getMainEmotion(), entity.getPhotoLocalKey(), entity.getPhotoObjectKey(),
                photoUrl, entity.getMemo());
    }
}
