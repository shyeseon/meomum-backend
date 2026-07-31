package com.mumeom.backend.common.security;

/**
 * 인증된 요청 컨텍스트. user_id(ULID)만 보관 — 이메일·닉네임 등 개인정보는 담지 않는다.
 */
public record UserPrincipal(String userId) {
}
