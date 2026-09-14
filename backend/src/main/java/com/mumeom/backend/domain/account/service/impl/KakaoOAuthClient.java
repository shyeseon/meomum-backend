package com.mumeom.backend.domain.account.service.impl;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.mumeom.backend.common.exception.BusinessException;
import com.mumeom.backend.common.exception.ErrorCode;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * 카카오 로그인(Authorization Code Grant) 연동.
 * 1) 인가 코드를 액세스 토큰으로 교환 https://kauth.kakao.com/oauth/token
 * 2) 그 토큰으로 사용자 정보 조회 https://kapi.kakao.com/v2/user/me
 * 카카오 액세스 토큰 자체는 우리 서비스에 저장하지 않는다 — 로그인 순간에만 쓰고 버린다.
 */
@Component
@EnableConfigurationProperties(KakaoProperties.class)
public class KakaoOAuthClient {

    private static final Logger log = LoggerFactory.getLogger(KakaoOAuthClient.class);
    private static final ObjectMapper MAPPER = new ObjectMapper();

    private final RestClient restClient;
    private final KakaoProperties properties;

    public KakaoOAuthClient(KakaoProperties properties) {
        this.properties = properties;
        this.restClient = RestClient.builder().build();
    }

    public record KakaoUserInfo(String oauthId, String email, String nickname) {
    }

    public KakaoUserInfo fetchUserInfo(String code, String redirectUri) {
        if (properties.restApiKey() == null || properties.restApiKey().isBlank()) {
            throw new BusinessException(ErrorCode.INTERNAL_ERROR, "카카오 로그인이 설정되지 않았습니다.");
        }
        String kakaoAccessToken = exchangeCodeForToken(code, redirectUri);
        return fetchUserInfoByAccessToken(kakaoAccessToken);
    }

    /**
     * 네이티브 앱(카카오 SDK 앱 전환 로그인)에서 이미 발급받은 카카오 액세스 토큰으로 바로 사용자 정보를 조회한다.
     * 웹/인가코드 흐름과 달리 code→token 교환 단계가 없다 — 토큰 자체를 클라이언트가 이미 들고 있기 때문.
     */
    public KakaoUserInfo fetchUserInfoByAccessToken(String kakaoAccessToken) {
        return fetchUserInfo(kakaoAccessToken);
    }

    private String exchangeCodeForToken(String code, String redirectUri) {
        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("grant_type", "authorization_code");
        form.add("client_id", properties.restApiKey());
        form.add("redirect_uri", redirectUri);
        form.add("code", code);
        if (properties.clientSecret() != null && !properties.clientSecret().isBlank()) {
            form.add("client_secret", properties.clientSecret());
        }

        String responseBody;
        try {
            responseBody = restClient.post()
                    .uri(properties.tokenUri())
                    .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                    .header(HttpHeaders.ACCEPT, MediaType.APPLICATION_JSON_VALUE)
                    .body(form)
                    .retrieve()
                    .body(String.class);
        } catch (RestClientException e) {
            // 인가 코드가 만료·재사용됐거나 redirect_uri가 카카오 콘솔 등록값과 다른 경우 여기서 실패한다.
            // TODO(임시 디버깅용): 원인 파악 후 이 로그 줄은 지운다 — 카카오 응답 본문에 민감정보는 없지만 습관적으로 남기지 않는다.
            log.warn("카카오 토큰 교환 실패: {}", e.getMessage());
            throw new BusinessException(ErrorCode.INVALID_INPUT, "카카오 로그인에 실패했어요. 다시 시도해주세요.");
        }

        try {
            JsonNode root = MAPPER.readTree(responseBody);
            String accessToken = root.path("access_token").asText(null);
            if (accessToken == null || accessToken.isBlank()) {
                throw new BusinessException(ErrorCode.INVALID_INPUT, "카카오 로그인에 실패했어요. 다시 시도해주세요.");
            }
            return accessToken;
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            throw new BusinessException(ErrorCode.INTERNAL_ERROR, "카카오 응답을 처리하지 못했습니다.");
        }
    }

    private KakaoUserInfo fetchUserInfo(String kakaoAccessToken) {
        String responseBody;
        try {
            responseBody = restClient.get()
                    .uri(properties.userInfoUri())
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + kakaoAccessToken)
                    .retrieve()
                    .body(String.class);
        } catch (RestClientException e) {
            throw new BusinessException(ErrorCode.INTERNAL_ERROR, "카카오 사용자 정보를 가져오지 못했습니다.");
        }

        try {
            JsonNode root = MAPPER.readTree(responseBody);
            String oauthId = root.path("id").asText(null);
            if (oauthId == null || oauthId.isBlank()) {
                throw new BusinessException(ErrorCode.INTERNAL_ERROR, "카카오 사용자 정보가 비어있습니다.");
            }
            JsonNode account = root.path("kakao_account");
            // 이메일 제공 동의는 선택 항목이라 없을 수 있다 — 없으면 뒤(AuthServiceImpl)에서 대체 이메일을 만든다.
            String email = account.path("email_needs_agreement").asBoolean(false)
                    ? null
                    : account.path("email").asText(null);
            String nickname = account.path("profile").path("nickname").asText(null);
            return new KakaoUserInfo(oauthId, email, nickname);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            throw new BusinessException(ErrorCode.INTERNAL_ERROR, "카카오 응답을 처리하지 못했습니다.");
        }
    }
}
