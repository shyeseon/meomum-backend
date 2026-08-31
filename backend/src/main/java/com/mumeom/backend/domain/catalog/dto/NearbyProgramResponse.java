package com.mumeom.backend.domain.catalog.dto;

/**
 * "프로그램 추가" 추천 목록 한 건. 이미 일정에 담은 프로그램의 시설 좌표를 기준으로
 * PostGIS ST_DWithin/거리순 정렬한 결과라 distanceMeters가 항상 채워진다.
 */
public record NearbyProgramResponse(
        String programId,
        String facilityId,
        String facilityName,
        String baseAddr,
        String programName,
        String durationType,
        Integer durationMin,
        boolean needsReservation,
        String priceText,
        String difficulty,
        int distanceMeters
) {
}
