package com.mumeom.backend.domain.account.entity;

import lombok.Getter;

import java.time.Instant;

@Getter
public class UserConsent {

    private final String consentId;
    private final String userId;
    private final String consentType;
    private final String policyVersion;
    private final String policyHash;
    private final boolean required;
    private final boolean agreed;
    private final String collectionChannel;
    private final Instant agreedAt;
    private final Instant withdrawnAt;

    public UserConsent(String consentId, String userId, String consentType, String policyVersion,
                        String policyHash, boolean required, boolean agreed, String collectionChannel,
                        Instant agreedAt, Instant withdrawnAt) {
        this.consentId = consentId;
        this.userId = userId;
        this.consentType = consentType;
        this.policyVersion = policyVersion;
        this.policyHash = policyHash;
        this.required = required;
        this.agreed = agreed;
        this.collectionChannel = collectionChannel;
        this.agreedAt = agreedAt;
        this.withdrawnAt = withdrawnAt;
    }
}
