package com.mumeom.backend.domain.wellness.controller;

import com.mumeom.backend.common.response.ApiResponse;
import com.mumeom.backend.common.security.UserPrincipal;
import com.mumeom.backend.domain.wellness.dto.DailyWellnessRequest;
import com.mumeom.backend.domain.wellness.dto.DailyWellnessResponse;
import com.mumeom.backend.domain.wellness.service.DailyWellnessService;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/wellness/daily")
public class DailyWellnessController {

    private final DailyWellnessService dailyWellnessService;

    public DailyWellnessController(DailyWellnessService dailyWellnessService) {
        this.dailyWellnessService = dailyWellnessService;
    }

    @PutMapping("/today")
    public ApiResponse<Void> upsertToday(@AuthenticationPrincipal UserPrincipal principal,
                                          @RequestBody @Valid DailyWellnessRequest request) {
        dailyWellnessService.upsertToday(principal.userId(), request);
        return ApiResponse.ok();
    }

    @GetMapping
    public ApiResponse<List<DailyWellnessResponse>> getRecent(@AuthenticationPrincipal UserPrincipal principal,
                                                               @RequestParam(defaultValue = "30") int limit) {
        List<DailyWellnessResponse> response = dailyWellnessService.getRecent(principal.userId(), limit)
                .stream().map(DailyWellnessResponse::from).toList();
        return ApiResponse.ok(response);
    }
}
