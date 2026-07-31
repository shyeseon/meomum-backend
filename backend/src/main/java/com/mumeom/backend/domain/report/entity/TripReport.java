package com.mumeom.backend.domain.report.entity;

import lombok.Getter;

import java.time.Instant;

/** 숫자 계산은 서버(computedJson), 문장화는 AI(reportJson) 담당 — 역할을 섞지 않는다. */
@Getter
public class TripReport {

    private final String reportId;
    private final String tripId;
    private final String userId;
    private final String jobId;
    private final String computedJson;
    private final String reportJson;
    private final String summaryText;
    private final Instant createdAt;

    public TripReport(String reportId, String tripId, String userId, String jobId, String computedJson,
                       String reportJson, String summaryText, Instant createdAt) {
        this.reportId = reportId;
        this.tripId = tripId;
        this.userId = userId;
        this.jobId = jobId;
        this.computedJson = computedJson;
        this.reportJson = reportJson;
        this.summaryText = summaryText;
        this.createdAt = createdAt;
    }
}
