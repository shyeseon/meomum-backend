package com.mumeom.backend.domain.wellness.controller;

import com.mumeom.backend.common.response.ApiResponse;
import com.mumeom.backend.common.security.UserPrincipal;
import com.mumeom.backend.domain.wellness.dto.WellnessQuestionResponse;
import com.mumeom.backend.domain.wellness.dto.WellnessTypeCheckRequest;
import com.mumeom.backend.domain.wellness.dto.WellnessTypeResultResponse;
import com.mumeom.backend.domain.wellness.service.WellnessTypeService;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/wellness/type-check")
public class WellnessTypeController {

    private final WellnessTypeService wellnessTypeService;

    public WellnessTypeController(WellnessTypeService wellnessTypeService) {
        this.wellnessTypeService = wellnessTypeService;
    }

    @GetMapping("/questions")
    public ApiResponse<List<WellnessQuestionResponse>> getQuestions() {
        return ApiResponse.ok(wellnessTypeService.getQuestions());
    }

    @PostMapping
    public ApiResponse<WellnessTypeResultResponse> submit(@AuthenticationPrincipal UserPrincipal principal,
                                                            @RequestBody @Valid WellnessTypeCheckRequest request) {
        return ApiResponse.ok(WellnessTypeResultResponse.from(
                wellnessTypeService.submitCheck(principal.userId(), request)));
    }

    @GetMapping("/current")
    public ApiResponse<WellnessTypeResultResponse> getCurrent(@AuthenticationPrincipal UserPrincipal principal) {
        return ApiResponse.ok(WellnessTypeResultResponse.from(
                wellnessTypeService.getCurrentResult(principal.userId())));
    }
}
