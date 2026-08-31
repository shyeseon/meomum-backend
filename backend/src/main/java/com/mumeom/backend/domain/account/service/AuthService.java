package com.mumeom.backend.domain.account.service;

import com.mumeom.backend.domain.account.dto.SignupRequest;
import com.mumeom.backend.domain.account.dto.TokenPairResponse;

public interface AuthService {

    String signup(SignupRequest request);

    TokenPairResponse login(String email, String rawPassword, String deviceLabel, String userAgent, String ipAddress);

    /** redirectUri는 프론트가 카카오 인가 요청 때 보낸 값과 반드시 같아야 한다(카카오 콘솔 등록값 포함). */
    TokenPairResponse loginWithKakao(String code, String redirectUri, String deviceLabel, String userAgent, String ipAddress);

    TokenPairResponse refresh(String rawRefreshToken);

    void logout(String rawRefreshToken);
}
