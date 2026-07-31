package com.mumeom.backend.domain.catalog.dto;

import com.mumeom.backend.domain.catalog.entity.Bookmark;

public record BookmarkResponse(String targetType, String targetId, String titleSnapshot, String imageUrlSnapshot) {
    public static BookmarkResponse from(Bookmark bookmark) {
        return new BookmarkResponse(bookmark.getTargetType(), bookmark.getTargetId(),
                bookmark.getTitleSnapshot(), bookmark.getImageUrlSnapshot());
    }
}
