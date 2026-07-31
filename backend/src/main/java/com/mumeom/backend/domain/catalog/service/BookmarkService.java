package com.mumeom.backend.domain.catalog.service;

import com.mumeom.backend.domain.catalog.entity.Bookmark;

import java.util.List;

public interface BookmarkService {

    void addBookmark(String userId, String targetType, String targetId);

    void removeBookmark(String userId, String targetType, String targetId);

    List<Bookmark> getMyBookmarks(String userId);
}
