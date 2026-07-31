package com.mumeom.backend.domain.report.entity;

import lombok.Getter;

import java.time.Instant;

/** LLM 호출은 지연·실패가 정상 범주. HTTP 요청 안에서 대기시키지 않는다 (202 Accepted + 워커 처리). */
@Getter
public class ReportGenerationJob {

    private final String jobId;
    private final String tripId;
    private final String userId;
    private final String status;
    private final String inputHash;
    private final int attemptCount;
    private final Instant requestedAt;

    public ReportGenerationJob(String jobId, String tripId, String userId, String status, String inputHash,
                                int attemptCount, Instant requestedAt) {
        this.jobId = jobId;
        this.tripId = tripId;
        this.userId = userId;
        this.status = status;
        this.inputHash = inputHash;
        this.attemptCount = attemptCount;
        this.requestedAt = requestedAt;
    }

    public static ReportGenerationJob newRequest(String jobId, String tripId, String userId, String inputHash) {
        return new ReportGenerationJob(jobId, tripId, userId, "PENDING", inputHash, 0, Instant.now());
    }
}
