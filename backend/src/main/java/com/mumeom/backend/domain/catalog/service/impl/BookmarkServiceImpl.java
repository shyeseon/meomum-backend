package com.mumeom.backend.domain.catalog.service.impl;

import com.mumeom.backend.common.id.Ulid;
import com.mumeom.backend.domain.catalog.entity.Bookmark;
import com.mumeom.backend.domain.catalog.mapper.BookmarkMapper;
import com.mumeom.backend.domain.catalog.service.BookmarkService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Service
public class BookmarkServiceImpl implements BookmarkService {

    private final BookmarkMapper bookmarkMapper;

    public BookmarkServiceImpl(BookmarkMapper bookmarkMapper) {
        this.bookmarkMapper = bookmarkMapper;
    }

    @Override
    @Transactional
    public void addBookmark(String userId, String targetType, String targetId) {
        // TODO: targetType(FACILITY/PROGRAM)에 따라 스냅샷 이름·이미지를 조회해 채운다.
        bookmarkMapper.insert(new Bookmark(Ulid.generate(), userId, targetType, targetId, "", null, null, Instant.now()));
    }

    @Override
    @Transactional
    public void removeBookmark(String userId, String targetType, String targetId) {
        bookmarkMapper.delete(userId, targetType, targetId);
    }

    @Override
    public List<Bookmark> getMyBookmarks(String userId) {
        return bookmarkMapper.findByUser(userId);
    }
}
