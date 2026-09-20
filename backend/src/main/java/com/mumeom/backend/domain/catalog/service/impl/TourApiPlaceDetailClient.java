package com.mumeom.backend.domain.catalog.service.impl;

import com.fasterxml.jackson.databind.JsonNode;
import com.mumeom.backend.common.exception.BusinessException;
import com.mumeom.backend.common.exception.ErrorCode;
import com.mumeom.backend.domain.batch.service.impl.TourApiClient;
import com.mumeom.backend.domain.catalog.dto.TourPlaceDetailResponse;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

/**
 * 시설 주변(맛집/관광지/숙소) 추천에서 한 곳의 상세를 보여줄 때 쓴다. {@link TourApiNearbyClient}가
 * 목록을 실시간 조회해서 버리는 것과 같은 정책 — 여기서도 detailCommon2/detailIntro2를 그 자리에서
 * 조회해서 응답에만 쓰고 DB에는 저장하지 않는다(TourApiSyncService의 174개 웰니스 시설 배치와는 별개).
 */
@Component
public class TourApiPlaceDetailClient {

    private final TourApiClient tourApiClient;

    public TourApiPlaceDetailClient(TourApiClient tourApiClient) {
        this.tourApiClient = tourApiClient;
    }

    public TourPlaceDetailResponse fetch(String contentId, String contentTypeId) {
        if (!tourApiClient.isConfigured()) {
            throw new BusinessException(ErrorCode.INTERNAL_ERROR, "장소 상세 조회가 설정되지 않았습니다.");
        }

        JsonNode common = tourApiClient.fetchDetailCommon(contentId, contentTypeId);
        JsonNode intro = tourApiClient.fetchDetailIntro(contentId, contentTypeId);
        if (common == null && intro == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "장소 정보를 찾을 수 없습니다.");
        }

        String title = common != null ? common.path("title").asText(null) : null;
        String addr = common != null ? common.path("addr1").asText(null) : null;
        BigDecimal mapX = common != null ? parseDecimal(common.path("mapx").asText(null)) : null;
        BigDecimal mapY = common != null ? parseDecimal(common.path("mapy").asText(null)) : null;
        String image = common != null ? common.path("firstimage").asText(null) : null;
        String tel = common != null ? common.path("tel").asText(null) : null;
        String overview = common != null ? common.path("overview").asText(null) : null;

        // detailIntro2는 contentTypeId별로 필드명이 다르다: 관광지(12)=usetime/restdate/parking,
        // 음식점(39)=opentimefood/restdatefood/parkingfood, 숙박(32)=checkintime/-/parkingamenity.
        String useTime = intro != null ? firstNonBlank(
                intro.path("usetime").asText(null),
                intro.path("opentimefood").asText(null),
                intro.path("checkintime").asText(null)) : null;
        String restDate = intro != null ? firstNonBlank(
                intro.path("restdate").asText(null),
                intro.path("restdatefood").asText(null)) : null;
        String parking = intro != null ? firstNonBlank(
                intro.path("parking").asText(null),
                intro.path("parkingfood").asText(null),
                intro.path("parkingamenity").asText(null)) : null;

        return new TourPlaceDetailResponse(contentId, contentTypeId, title, addr, mapX, mapY,
                image, tel, overview, useTime, restDate, parking);
    }

    private static String firstNonBlank(String... values) {
        for (String value : values) {
            if (value != null && !value.isBlank()) return value;
        }
        return null;
    }

    private static BigDecimal parseDecimal(String value) {
        if (value == null || value.isBlank()) return null;
        try {
            return new BigDecimal(value);
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
