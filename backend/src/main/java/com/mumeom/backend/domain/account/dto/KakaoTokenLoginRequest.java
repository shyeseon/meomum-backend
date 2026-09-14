package com.mumeom.backend.domain.account.dto;

import jakarta.validation.constraints.NotBlank;

/** 네이티브 앱(카카오 SDK 앱 전환 로그인)이 이미 발급받은 카카오 액세스 토큰을 그대로 넘길 때 쓴다. */
public record KakaoTokenLoginRequest(
        @NotBlank String accessToken
) {
}
