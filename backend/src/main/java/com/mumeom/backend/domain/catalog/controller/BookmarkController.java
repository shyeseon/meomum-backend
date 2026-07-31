package com.mumeom.backend.domain.catalog.controller;

import com.mumeom.backend.common.response.ApiResponse;
import com.mumeom.backend.common.security.UserPrincipal;
import com.mumeom.backend.domain.catalog.dto.BookmarkRequest;
import com.mumeom.backend.domain.catalog.dto.BookmarkResponse;
import com.mumeom.backend.domain.catalog.service.BookmarkService;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/bookmarks")
public class BookmarkController {

    private final BookmarkService bookmarkService;

    public BookmarkController(BookmarkService bookmarkService) {
        this.bookmarkService = bookmarkService;
    }

    @GetMapping
    public ApiResponse<List<BookmarkResponse>> getMine(@AuthenticationPrincipal UserPrincipal principal) {
        List<BookmarkResponse> response = bookmarkService.getMyBookmarks(principal.userId())
                .stream().map(BookmarkResponse::from).toList();
        return ApiResponse.ok(response);
    }

    @PostMapping
    public ApiResponse<Void> add(@AuthenticationPrincipal UserPrincipal principal,
                                  @RequestBody @Valid BookmarkRequest request) {
        bookmarkService.addBookmark(principal.userId(), request.targetType(), request.targetId());
        return ApiResponse.ok();
    }

    @DeleteMapping
    public ApiResponse<Void> remove(@AuthenticationPrincipal UserPrincipal principal,
                                     @RequestParam String targetType, @RequestParam String targetId) {
        bookmarkService.removeBookmark(principal.userId(), targetType, targetId);
        return ApiResponse.ok();
    }
}
