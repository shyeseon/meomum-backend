package com.mumeom.backend.common.web;

import org.springframework.web.util.UriComponentsBuilder;

import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * 공공데이터포털(data.go.kr) TourAPI 서비스키를 안전하게 붙여서 URI를 만든다.
 *
 * 포털은 인증키를 Encoding(이미 %XX로 퍼센트 인코딩됨)과 Decoding(원문) 두 형태로 준다.
 * 어느 쪽을 붙여넣었는지 코드가 강제할 수 없어서, UriComponentsBuilder에 그대로 queryParam으로
 * 넘기면 두 경우 모두 깨진다 — Encoding 키를 build(true)(이미 인코딩됨 가정)로 넘기면 값 중간에
 * 불완전한 %XX가 있을 때 검증에서 터지고(우리가 만난 "Invalid encoded sequence %3"), Decoding 키를
 * build(false)로 넘기면 +, /, = 같은 특수문자가 그대로 나가 서명이 깨진다.
 * 그래서 serviceKey만 따로 떼어, 이미 인코딩된 값인지 패턴으로 판별한 뒤 필요할 때만 인코딩해서 붙인다.
 */
public final class TourApiUriBuilder {

    private static final Pattern ALREADY_ENCODED = Pattern.compile("%[0-9A-Fa-f]{2}");

    private TourApiUriBuilder() {
    }

    /** baseUrl(예: https://apis.data.go.kr/B551011/KorService2) + path(예: /areaBasedList2) + 나머지 쿼리 파라미터. */
    public static URI build(String baseUrl, String path, String serviceKey, Map<String, ?> params) {
        UriComponentsBuilder builder = UriComponentsBuilder.fromUriString(baseUrl + path);
        Map<String, ?> safeParams = params != null ? params : new LinkedHashMap<>();
        for (Map.Entry<String, ?> entry : safeParams.entrySet()) {
            if (entry.getValue() != null) {
                builder.queryParam(entry.getKey(), entry.getValue());
            }
        }
        String withoutKey = builder.build().encode(StandardCharsets.UTF_8).toUriString();

        String encodedKey = ALREADY_ENCODED.matcher(serviceKey).find()
                ? serviceKey
                : URLEncoder.encode(serviceKey, StandardCharsets.UTF_8);
        String separator = withoutKey.contains("?") ? "&" : "?";
        return URI.create(withoutKey + separator + "serviceKey=" + encodedKey);
    }
}
