package com.mumeom.backend.domain.catalog.entity;

import lombok.Getter;

import java.time.Instant;

@Getter
public class Bookmark {

    private final String bookmarkId;
    private final String userId;
    private final String targetType;
    private final String targetId;
    private final String titleSnapshot;
    private final String imageUrlSnapshot;
    private final String regionName;
    private final Instant createdAt;

    public Bookmark(String bookmarkId, String userId, String targetType, String targetId, String titleSnapshot,
                     String imageUrlSnapshot, String regionName, Instant createdAt) {
        this.bookmarkId = bookmarkId;
        this.userId = userId;
        this.targetType = targetType;
        this.targetId = targetId;
        this.titleSnapshot = titleSnapshot;
        this.imageUrlSnapshot = imageUrlSnapshot;
        this.regionName = regionName;
        this.createdAt = createdAt;
    }
}
