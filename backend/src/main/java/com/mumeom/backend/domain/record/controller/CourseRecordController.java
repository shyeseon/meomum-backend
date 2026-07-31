package com.mumeom.backend.domain.record.controller;

import com.mumeom.backend.common.response.ApiResponse;
import com.mumeom.backend.common.security.UserPrincipal;
import com.mumeom.backend.domain.record.dto.CourseRecordResponse;
import com.mumeom.backend.domain.record.dto.RecordScoreRequest;
import com.mumeom.backend.domain.record.service.CourseRecordService;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/trips/{tripId}/items/{itineraryItemId}/records")
public class CourseRecordController {

    private final CourseRecordService courseRecordService;

    public CourseRecordController(CourseRecordService courseRecordService) {
        this.courseRecordService = courseRecordService;
    }

    @PostMapping
    public ApiResponse<CourseRecordResponse> record(@AuthenticationPrincipal UserPrincipal principal,
                                                      @PathVariable String tripId,
                                                      @PathVariable String itineraryItemId,
                                                      @RequestBody @Valid RecordScoreRequest request) {
        return ApiResponse.ok(CourseRecordResponse.from(
                courseRecordService.record(principal.userId(), tripId, itineraryItemId, request)));
    }

    @GetMapping
    public ApiResponse<List<CourseRecordResponse>> getByTrip(@AuthenticationPrincipal UserPrincipal principal,
                                                               @PathVariable String tripId,
                                                               @PathVariable String itineraryItemId) {
        List<CourseRecordResponse> response = courseRecordService.getByTrip(principal.userId(), tripId)
                .stream().map(CourseRecordResponse::from).toList();
        return ApiResponse.ok(response);
    }
}
