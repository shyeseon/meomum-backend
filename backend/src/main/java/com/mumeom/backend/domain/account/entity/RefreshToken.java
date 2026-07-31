package com.mumeom.backend.domain.account.entity;

import lombok.Getter;

import java.time.Instant;

@Getter
public class RefreshToken {

    private final String tokenId;
    private final String userId;
    private final String tokenHash;
    private final String deviceLabel;
    private final String userAgent;
    private final String ipAddress;
    private final Instant issuedAt;
    private final Instant expiresAt;
    private final Instant rotatedAt;
    private final Instant revokedAt;
    private final String revokeReason;

    public RefreshToken(String tokenId, String userId, String tokenHash, String deviceLabel, String userAgent,
                         String ipAddress, Instant issuedAt, Instant expiresAt, Instant rotatedAt,
                         Instant revokedAt, String revokeReason) {
        this.tokenId = tokenId;
        this.userId = userId;
        this.tokenHash = tokenHash;
        this.deviceLabel = deviceLabel;
        this.userAgent = userAgent;
        this.ipAddress = ipAddress;
        this.issuedAt = issuedAt;
        this.expiresAt = expiresAt;
        this.rotatedAt = rotatedAt;
        this.revokedAt = revokedAt;
        this.revokeReason = revokeReason;
    }

    public static RefreshToken issue(String tokenId, String userId, String tokenHash, String deviceLabel,
                                      String userAgent, String ipAddress, Instant expiresAt) {
        return new RefreshToken(tokenId, userId, tokenHash, deviceLabel, userAgent, ipAddress,
                Instant.now(), expiresAt, null, null, null);
    }
}
