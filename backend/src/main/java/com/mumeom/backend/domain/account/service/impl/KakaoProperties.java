package com.mumeom.backend.domain.account.service.impl;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * restApiKey = 카카오 개발자 콘솔의 "REST API 키" (앱 키 중 하나, client_id로 쓰인다).
 * clientSecret = 콘솔에서 "Client Secret" 활성화했을 때만 채운다. 비활성 상태면 비워둬도 된다.
 */
@ConfigurationProperties(prefix = "mumeom.kakao")
public record KakaoProperties(String restApiKey, String clientSecret, String tokenUri, String userInfoUri) {
}
