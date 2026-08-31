package com.mumeom.backend.domain.catalog.service.impl;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.mumeom.backend.common.exception.BusinessException;
import com.mumeom.backend.common.exception.ErrorCode;
import com.mumeom.backend.common.web.TourApiUriBuilder;
import com.mumeom.backend.domain.catalog.dto.NearbyPlaceResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.math.BigDecimal;
import java.net.URI;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 한국관광공사 TourAPI locationBasedList2 연동. 시설의 좌표(mapX/mapY) 기준 반경 내 맛집(39)/관광지(12)를
 * 거리순으로 조회한다. 조회 결과는 저장하지 않고 응답 화면에만 쓰고 버린다(TourApiSyncService의 174개
 * 웰니스 시설 동기화와는 별개 — 이쪽은 실시간 프록시 호출).
 */
@Slf4j
@Component
public class TourApiNearbyClient {

    /** TourAPI 콘텐츠타입ID: 12=관광지, 32=숙박, 39=음식점. */
    public static final String CONTENT_TYPE_TOUR_SPOT = "12";
    public static final String CONTENT_TYPE_STAY = "32";
    public static final String CONTENT_TYPE_RESTAURANT = "39";

    private final RestClient restClient;
    private final String baseUrl;
    private final String serviceKey;

    public TourApiNearbyClient(@Value("${mumeom.tour-api.base-url}") String baseUrl,
                                @Value("${mumeom.tour-api.service-key:}") String serviceKey) {
        this.restClient = RestClient.builder().build();
        this.baseUrl = baseUrl;
        this.serviceKey = serviceKey;
    }

    public List<NearbyPlaceResponse> findNearby(BigDecimal mapX, BigDecimal mapY, String contentTypeId, int radiusMeters) {
        if (serviceKey == null || serviceKey.isBlank()) {
            throw new BusinessException(ErrorCode.INTERNAL_ERROR, "주변 정보 조회가 설정되지 않았습니다.");
        }
        if (mapX == null || mapY == null) {
            throw new BusinessException(ErrorCode.INTERNAL_ERROR, "이 시설은 좌표 정보가 없어 주변 장소를 찾을 수 없습니다.");
        }

        // serviceKey는 공공데이터포털에서 Encoding/Decoding 두 형태로 발급되어 어느 쪽이 들어올지
        // 코드가 강제할 수 없다 — TourApiUriBuilder가 형태를 판별해 안전하게 인코딩해서 붙인다.
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("MobileOS", "ETC");
        params.put("MobileApp", "mumeom");
        params.put("_type", "json");
        params.put("numOfRows", 20);
        params.put("pageNo", 1);
        params.put("arrange", "E"); // 거리순
        params.put("contentTypeId", contentTypeId);
        params.put("mapX", mapX.toPlainString());
        params.put("mapY", mapY.toPlainString());
        params.put("radius", radiusMeters);
        URI uri = TourApiUriBuilder.build(baseUrl, "/locationBasedList2", serviceKey, params);

        String responseBody;
        try {
            responseBody = restClient.get().uri(uri).retrieve().body(String.class);
        } catch (RestClientException e) {
            log.warn("TourAPI locationBasedList2 호출 실패: {}", e.getMessage());
            throw new BusinessException(ErrorCode.INTERNAL_ERROR, "주변 장소를 불러오지 못했어요.");
        }

        return parse(responseBody);
    }

    private List<NearbyPlaceResponse> parse(String responseBody) {
        List<NearbyPlaceResponse> results = new ArrayList<>();
        try {
            JsonNode root = new ObjectMapper().readTree(responseBody);
            JsonNode header = root.path("response").path("header");
            String resultCode = header.path("resultCode").asText("");
            if (!"0000".equals(resultCode)) {
                log.warn("TourAPI locationBasedList2 응답 오류: resultCode={}, msg={}",
                        resultCode, header.path("resultMsg").asText(""));
                return results;
            }

            JsonNode items = root.path("response").path("body").path("items").path("item");
            if (items.isMissingNode()) return results;
            for (JsonNode item : items) {
                results.add(new NearbyPlaceResponse(
                        item.path("contentid").asText(null),
                        item.path("contenttypeid").asText(null),
                        item.path("title").asText(""),
                        item.path("addr1").asText(null),
                        parseDecimal(item.path("mapx").asText(null)),
                        parseDecimal(item.path("mapy").asText(null)),
                        item.path("firstimage").asText(null),
                        parseInt(item.path("dist").asText(null)),
                        item.path("tel").asText(null)));
            }
        } catch (Exception e) {
            log.warn("TourAPI locationBasedList2 응답 파싱 실패", e);
        }
        return results;
    }

    private BigDecimal parseDecimal(String value) {
        if (value == null || value.isBlank()) return null;
        try {
            return new BigDecimal(value);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private Integer parseInt(String value) {
        if (value == null || value.isBlank()) return null;
        try {
            return (int) Double.parseDouble(value);
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
