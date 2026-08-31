package com.mumeom.backend.domain.batch.service.impl;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.mumeom.backend.common.web.TourApiUriBuilder;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.net.URI;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 한국관광공사 TourAPI(국문 관광정보 서비스 4.0) LIST/DETAIL 호출. 원문은 그대로 반환하고,
 * 파싱·저장은 {@link TourApiSyncServiceImpl}이 담당한다 — 이 클래스는 순수 HTTP 클라이언트.
 *
 * areaBasedList2는 4.0부터 시도/시군구 필터를 법정동 코드(lDongRegnCd/lDongSignguCd)로 받는다
 * (구 areaCode 체계가 아님). facilities.ldong_regn_cd와 코드 체계가 일치하는 이유가 이것이다.
 */
@Slf4j
@Component
public class TourApiClient {

    private static final ObjectMapper MAPPER = new ObjectMapper();
    private static final int PAGE_SIZE = 100;

    private final RestClient restClient;
    private final String baseUrl;
    private final String serviceKey;

    public TourApiClient(@Value("${mumeom.tour-api.base-url}") String baseUrl,
                          @Value("${mumeom.tour-api.service-key:}") String serviceKey) {
        this.restClient = RestClient.builder().build();
        this.baseUrl = baseUrl;
        this.serviceKey = serviceKey;
    }

    public boolean isConfigured() {
        return serviceKey != null && !serviceKey.isBlank();
    }

    /** 법정동 시도코드(ldongRegnCd) 기준 목록을 contentTypeId별로 전 페이지 수집한다. */
    public List<JsonNode> fetchAreaBasedList(String ldongRegnCd, String contentTypeId) {
        List<JsonNode> results = new ArrayList<>();
        int pageNo = 1;
        while (true) {
            JsonNode body = callList(ldongRegnCd, contentTypeId, pageNo);
            if (body == null) break;

            JsonNode items = body.path("items").path("item");
            if (items.isMissingNode() || !items.isArray() || items.isEmpty()) break;
            for (JsonNode item : items) {
                results.add(item);
            }

            int totalCount = body.path("totalCount").asInt(0);
            if ((long) pageNo * PAGE_SIZE >= totalCount) break;
            pageNo++;
        }
        return results;
    }

    private JsonNode callList(String ldongRegnCd, String contentTypeId, int pageNo) {
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("MobileOS", "ETC");
        params.put("MobileApp", "mumeom");
        params.put("_type", "json");
        params.put("numOfRows", PAGE_SIZE);
        params.put("pageNo", pageNo);
        params.put("arrange", "C");
        params.put("contentTypeId", contentTypeId);
        params.put("lDongRegnCd", ldongRegnCd);
        URI uri = TourApiUriBuilder.build(baseUrl, "/areaBasedList2", serviceKey, params);

        try {
            String responseBody = restClient.get().uri(uri).retrieve().body(String.class);
            JsonNode root = MAPPER.readTree(responseBody);
            JsonNode header = root.path("response").path("header");
            if (!"0000".equals(header.path("resultCode").asText(""))) {
                log.warn("TourAPI areaBasedList2 응답 오류: {}", header.path("resultMsg").asText(""));
                return null;
            }
            return root.path("response").path("body");
        } catch (Exception e) {
            log.warn("TourAPI areaBasedList2 호출 실패: ldongRegnCd={}, contentTypeId={}, page={}, msg={}",
                    ldongRegnCd, contentTypeId, pageNo, e.getMessage());
            return null;
        }
    }

    /** 공통정보(개요·주소·좌표·이미지 등). */
    public JsonNode fetchDetailCommon(String contentId, String contentTypeId) {
        Map<String, Object> extra = new LinkedHashMap<>();
        extra.put("overviewYN", "Y");
        extra.put("firstImageYN", "Y");
        extra.put("addrinfoYN", "Y");
        extra.put("mapinfoYN", "Y");
        return callDetail("/detailCommon2", contentId, contentTypeId, extra);
    }

    /** 소개정보(이용시간·휴무일·주차 등 contentTypeId별 필드가 다르다). */
    public JsonNode fetchDetailIntro(String contentId, String contentTypeId) {
        return callDetail("/detailIntro2", contentId, contentTypeId, Map.of());
    }

    private JsonNode callDetail(String path, String contentId, String contentTypeId, Map<String, Object> extra) {
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("MobileOS", "ETC");
        params.put("MobileApp", "mumeom");
        params.put("_type", "json");
        params.put("contentId", contentId);
        params.put("contentTypeId", contentTypeId);
        params.putAll(extra);
        URI uri = TourApiUriBuilder.build(baseUrl, path, serviceKey, params);

        try {
            String responseBody = restClient.get().uri(uri).retrieve().body(String.class);
            JsonNode root = MAPPER.readTree(responseBody);
            JsonNode header = root.path("response").path("header");
            if (!"0000".equals(header.path("resultCode").asText(""))) {
                log.warn("TourAPI {} 응답 오류: contentId={}, msg={}", path, contentId, header.path("resultMsg").asText(""));
                return null;
            }
            JsonNode item = root.path("response").path("body").path("items").path("item");
            return item.isArray() ? item.path(0) : item;
        } catch (Exception e) {
            log.warn("TourAPI {} 호출 실패: contentId={}, msg={}", path, contentId, e.getMessage());
            return null;
        }
    }
}
