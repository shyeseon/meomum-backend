package com.mumeom.backend.domain.feed.controller;

import com.mumeom.backend.common.response.ApiResponse;
import com.mumeom.backend.common.security.UserPrincipal;
import com.mumeom.backend.domain.feed.dto.FeedItemResponse;
import com.mumeom.backend.domain.feed.dto.ReportShareRequest;
import com.mumeom.backend.domain.feed.dto.ShareTripRequest;
import com.mumeom.backend.domain.feed.dto.WeeklyBestResponse;
import com.mumeom.backend.domain.feed.service.FeedService;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/feed")
public class FeedController {

    private final FeedService feedService;

    public FeedController(FeedService feedService) {
        this.feedService = feedService;
    }

    @GetMapping
    public ApiResponse<List<FeedItemResponse>> getFeed(@RequestParam(required = false) String wellnessType,
                                                         @RequestParam(defaultValue = "0") int page,
                                                         @RequestParam(defaultValue = "20") int size) {
        List<FeedItemResponse> response = feedService.getPublicFeed(wellnessType, page, size)
                .stream().map(FeedItemResponse::from).toList();
        return ApiResponse.ok(response);
    }

    /** 데이터가 없으면 data=null을 반환한다(카드 자체를 숨기는 판단은 프론트가 한다). */
    @GetMapping("/weekly-best")
    public ApiResponse<WeeklyBestResponse> getWeeklyBest() {
        return ApiResponse.ok(feedService.getWeeklyBest().map(WeeklyBestResponse::from).orElse(null));
    }

    @PostMapping("/trips/{tripId}/share")
    public ApiResponse<Void> share(@AuthenticationPrincipal UserPrincipal principal,
                                    @PathVariable String tripId,
                                    @RequestBody @Valid ShareTripRequest request) {
        feedService.shareTrip(principal.userId(), tripId, request.reviewText());
        return ApiResponse.ok();
    }

    @DeleteMapping("/{shareId}")
    public ApiResponse<Void> unshare(@AuthenticationPrincipal UserPrincipal principal,
                                      @PathVariable String shareId) {
        feedService.unshare(principal.userId(), shareId);
        return ApiResponse.ok();
    }

    @PostMapping("/{shareId}/report")
    public ApiResponse<Void> report(@AuthenticationPrincipal UserPrincipal principal,
                                     @PathVariable String shareId,
                                     @RequestBody @Valid ReportShareRequest request) {
        feedService.report(principal.userId(), shareId, request.reasonCode(), request.reasonText());
        return ApiResponse.ok();
    }
}
