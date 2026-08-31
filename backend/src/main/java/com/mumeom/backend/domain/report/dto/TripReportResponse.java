package com.mumeom.backend.domain.report.dto;

import com.mumeom.backend.domain.report.entity.TripReport;

public record TripReportResponse(String reportId, String summaryText, String storyText,
                                  String recommendedActivity, String computedJson, String reportJson) {
    public static TripReportResponse from(TripReport entity) {
        return new TripReportResponse(entity.getReportId(), entity.getSummaryText(), entity.getStoryText(),
                entity.getRecommendedActivity(), entity.getComputedJson(), entity.getReportJson());
    }
}
