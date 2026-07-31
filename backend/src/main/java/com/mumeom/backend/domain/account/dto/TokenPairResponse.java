package com.mumeom.backend.domain.account.dto;

public record TokenPairResponse(String accessToken, String refreshToken, String tokenType) {

    public static TokenPairResponse of(String accessToken, String refreshToken) {
        return new TokenPairResponse(accessToken, refreshToken, "Bearer");
    }
}
