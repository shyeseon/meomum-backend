package com.mumeom.backend.domain.catalog.dto;

import java.math.BigDecimal;

/**
 * TourAPI locationBasedList2 응답 한 건. 셋로그 시설을 기준으로 반경 내 맛집/관광지를 보여줄 때 쓴다.
 * TourAPI 응답을 그대로 저장하지 않고 매 요청마다 조회해서 화면에만 쓰고 버린다(캐시 없음).
 */
public record NearbyPlaceResponse(
        String contentId,
        String contentTypeId,
        String title,
        String addr,
        BigDecimal mapX,
        BigDecimal mapY,
        String firstImage,
        Integer distanceMeters,
        String tel
) {
}
