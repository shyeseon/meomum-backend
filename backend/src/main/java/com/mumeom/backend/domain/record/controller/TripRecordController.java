package com.mumeom.backend.domain.record.controller;

import com.mumeom.backend.common.response.ApiResponse;
import com.mumeom.backend.common.security.UserPrincipal;
import com.mumeom.backend.domain.record.dto.RecordScoreRequest;
import com.mumeom.backend.domain.record.dto.TripRecordResponse;
import com.mumeom.backend.domain.record.service.TripRecordService;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/trips/{tripId}/records")
public class TripRecordController {

    private final TripRecordService tripRecordService;

    public TripRecordController(TripRecordService tripRecordService) {
        this.tripRecordService = tripRecordService;
    }

    @PostMapping
    public ApiResponse<Void> record(@AuthenticationPrincipal UserPrincipal principal,
                                     @PathVariable String tripId,
                                     @RequestBody @Valid RecordScoreRequest request) {
        tripRecordService.record(principal.userId(), tripId, request);
        return ApiResponse.ok();
    }

    /** 여행 단위 전/후 기록 목록 — 앱이 "여행 전/후 설문을 이미 했는지" 판단해 안내 배너를 띄우는 데 쓴다. */
    @GetMapping
    public ApiResponse<List<TripRecordResponse>> getByTrip(@AuthenticationPrincipal UserPrincipal principal,
                                                            @PathVariable String tripId) {
        List<TripRecordResponse> response = tripRecordService.getByTrip(principal.userId(), tripId)
                .stream().map(TripRecordResponse::from).toList();
        return ApiResponse.ok(response);
    }
}
