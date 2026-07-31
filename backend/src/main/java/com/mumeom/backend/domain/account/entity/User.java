package com.mumeom.backend.domain.account.entity;

import lombok.Getter;

import java.time.Instant;

@Getter
public class User {

    private final String userId;
    private final String email;
    private final String nickname;
    private final String passwordHash;
    private final String passwordAlgo;
    private final String profileImageObjectKey;
    private final String bio;
    private final String homeRegionCd;
    private final boolean pushEnabled;
    private final Instant emailVerifiedAt;
    private final Instant lastLoginAt;
    private final Instant createdAt;
    private final Instant updatedAt;
    private final Instant deletedAt;

    public User(String userId, String email, String nickname, String passwordHash, String passwordAlgo,
                String profileImageObjectKey, String bio, String homeRegionCd, boolean pushEnabled,
                Instant emailVerifiedAt, Instant lastLoginAt, Instant createdAt, Instant updatedAt,
                Instant deletedAt) {
        this.userId = userId;
        this.email = email;
        this.nickname = nickname;
        this.passwordHash = passwordHash;
        this.passwordAlgo = passwordAlgo;
        this.profileImageObjectKey = profileImageObjectKey;
        this.bio = bio;
        this.homeRegionCd = homeRegionCd;
        this.pushEnabled = pushEnabled;
        this.emailVerifiedAt = emailVerifiedAt;
        this.lastLoginAt = lastLoginAt;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
        this.deletedAt = deletedAt;
    }

    public static User newSignup(String userId, String email, String nickname, String passwordHash) {
        return new User(userId, email, nickname, passwordHash, "ARGON2ID",
                null, null, null, true,
                null, null, Instant.now(), null, null);
    }
}
