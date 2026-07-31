package com.mumeom.backend.domain.report.dto;

import com.mumeom.backend.domain.report.entity.ReportGenerationJob;

public record ReportJobResponse(String jobId, String status) {
    public static ReportJobResponse from(ReportGenerationJob job) {
        return new ReportJobResponse(job.getJobId(), job.getStatus());
    }
}
