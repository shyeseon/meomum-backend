package com.mumeom.backend.domain.account.dto;

public record TokenPairResponse(String accessToken, String refreshToken, String tokenType, boolean isNewUser) {

    public static TokenPairResponse of(String accessToken, String refreshToken) {
        return new TokenPairResponse(accessToken, refreshToken, "Bearer", false);
    }

    public static TokenPairResponse of(String accessToken, String refreshToken, boolean isNewUser) {
        return new TokenPairResponse(accessToken, refreshToken, "Bearer", isNewUser);
    }
}
