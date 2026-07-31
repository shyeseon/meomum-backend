package com.mumeom.backend.domain.record.controller;

import com.mumeom.backend.common.response.ApiResponse;
import com.mumeom.backend.common.security.UserPrincipal;
import com.mumeom.backend.domain.record.dto.RecordScoreRequest;
import com.mumeom.backend.domain.record.service.TripRecordService;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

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
}
