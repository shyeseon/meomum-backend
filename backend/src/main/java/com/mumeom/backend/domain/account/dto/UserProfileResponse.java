package com.mumeom.backend.domain.account.dto;

import com.mumeom.backend.domain.account.entity.User;

public record UserProfileResponse(
        String userId,
        String nickname,
        String bio,
        String homeRegionCd,
        String profileImageObjectKey
) {
    public static UserProfileResponse from(User user) {
        return new UserProfileResponse(
                user.getUserId(),
                user.getNickname(),
                user.getBio(),
                user.getHomeRegionCd(),
                user.getProfileImageObjectKey());
    }
}
