package com.mumeom.backend.domain.catalog.dto;

import java.math.BigDecimal;

/**
 * TourAPI detailCommon2/detailIntro2 응답을 합친 상세 한 건. 시설 nearby 추천(맛집/관광지/숙소)에서
 * 제목을 눌렀을 때만 조회하는 화면 전용 데이터로, DB에 저장하지 않고 매 요청마다 조회해서 버린다
 * (NearbyPlaceResponse와 동일한 캐시 없음 정책).
 */
public record TourPlaceDetailResponse(
        String contentId,
        String contentTypeId,
        String title,
        String addr,
        BigDecimal mapX,
        BigDecimal mapY,
        String image,
        String tel,
        String overview,
        String useTime,
        String restDate,
        String parking
) {
}
