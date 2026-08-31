package com.mumeom.backend.domain.account.dto;

import jakarta.validation.constraints.NotBlank;

/** redirectUri는 프론트가 카카오 인가 페이지로 보낼 때 쓴 값과 토큰 교환 시에도 동일해야 한다(OAuth 스펙). */
public record KakaoLoginRequest(
        @NotBlank String code,
        @NotBlank String redirectUri
) {
}
