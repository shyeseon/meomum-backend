package com.mumeom.backend.domain.report.controller;

import com.mumeom.backend.common.exception.BusinessException;
import com.mumeom.backend.common.exception.ErrorCode;
import com.mumeom.backend.common.response.ApiResponse;
import com.mumeom.backend.common.security.UserPrincipal;
import com.mumeom.backend.domain.report.dto.ReportJobResponse;
import com.mumeom.backend.domain.report.dto.TripReportResponse;
import com.mumeom.backend.domain.report.service.TripReportService;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/trips/{tripId}/reports")
public class TripReportController {

    private final TripReportService tripReportService;

    public TripReportController(TripReportService tripReportService) {
        this.tripReportService = tripReportService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.ACCEPTED)
    public ApiResponse<ReportJobResponse> requestGeneration(@AuthenticationPrincipal UserPrincipal principal,
                                                             @PathVariable String tripId) {
        return ApiResponse.ok(ReportJobResponse.from(
                tripReportService.requestGeneration(principal.userId(), tripId)));
    }

    @GetMapping
    public ApiResponse<TripReportResponse> getReport(@AuthenticationPrincipal UserPrincipal principal,
                                                      @PathVariable String tripId) {
        TripReportResponse response = tripReportService.getReport(principal.userId(), tripId)
                .map(TripReportResponse::from)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND, "리포트가 아직 생성되지 않았습니다."));
        return ApiResponse.ok(response);
    }
}
