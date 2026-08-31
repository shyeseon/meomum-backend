package com.mumeom.backend.domain.recommendation.controller;

import com.mumeom.backend.common.response.ApiResponse;
import com.mumeom.backend.common.security.UserPrincipal;
import com.mumeom.backend.domain.recommendation.dto.RecommendationResponse;
import com.mumeom.backend.domain.recommendation.service.RecommendationService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/recommendations")
public class RecommendationController {

    private final RecommendationService recommendationService;

    public RecommendationController(RecommendationService recommendationService) {
        this.recommendationService = recommendationService;
    }

    /** 웰니스 유형 검사 결과가 없으면 404(NOT_FOUND) — 프론트는 검사 화면으로 안내한다. */
    @GetMapping
    public ApiResponse<List<RecommendationResponse>> getRecommendations(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestParam(defaultValue = "10") int size) {
        return ApiResponse.ok(recommendationService.recommend(principal.userId(), size));
    }
}
