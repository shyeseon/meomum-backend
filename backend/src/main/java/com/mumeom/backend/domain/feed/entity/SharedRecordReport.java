package com.mumeom.backend.domain.feed.entity;

import lombok.Getter;

import java.time.Instant;

@Getter
public class SharedRecordReport {

    private final String reportId;
    private final String shareId;
    private final String reporterId;
    private final String reasonCode;
    private final String reasonText;
    private final String status;
    private final Instant createdAt;

    public SharedRecordReport(String reportId, String shareId, String reporterId, String reasonCode,
                               String reasonText, String status, Instant createdAt) {
        this.reportId = reportId;
        this.shareId = shareId;
        this.reporterId = reporterId;
        this.reasonCode = reasonCode;
        this.reasonText = reasonText;
        this.status = status;
        this.createdAt = createdAt;
    }
}
