package com.mumeom.backend.domain.account.service;

import com.mumeom.backend.domain.account.dto.SignupRequest;
import com.mumeom.backend.domain.account.dto.TokenPairResponse;

public interface AuthService {

    String signup(SignupRequest request);

    TokenPairResponse login(String email, String rawPassword, String deviceLabel, String userAgent, String ipAddress);

    TokenPairResponse refresh(String rawRefreshToken);

    void logout(String rawRefreshToken);
}
