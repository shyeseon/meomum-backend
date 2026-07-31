package com.mumeom.backend.domain.survey.controller;

import com.mumeom.backend.common.response.ApiResponse;
import com.mumeom.backend.common.security.UserPrincipal;
import com.mumeom.backend.domain.survey.dto.TripSurveyResponseDto;
import com.mumeom.backend.domain.survey.dto.TripSurveySubmitRequest;
import com.mumeom.backend.domain.survey.service.TripSurveyService;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/trips/{tripId}/surveys")
public class TripSurveyController {

    private final TripSurveyService tripSurveyService;

    public TripSurveyController(TripSurveyService tripSurveyService) {
        this.tripSurveyService = tripSurveyService;
    }

    @PostMapping
    public ApiResponse<TripSurveyResponseDto> submit(@AuthenticationPrincipal UserPrincipal principal,
                                                       @PathVariable String tripId,
                                                       @RequestBody @Valid TripSurveySubmitRequest request) {
        return ApiResponse.ok(TripSurveyResponseDto.from(
                tripSurveyService.submit(principal.userId(), tripId, request)));
    }

    @GetMapping
    public ApiResponse<List<TripSurveyResponseDto>> getByTrip(@AuthenticationPrincipal UserPrincipal principal,
                                                               @PathVariable String tripId) {
        List<TripSurveyResponseDto> response = tripSurveyService.getByTrip(principal.userId(), tripId)
                .stream().map(TripSurveyResponseDto::from).toList();
        return ApiResponse.ok(response);
    }
}
