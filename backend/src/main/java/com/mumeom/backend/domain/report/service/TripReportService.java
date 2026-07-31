package com.mumeom.backend.domain.report.service;

import com.mumeom.backend.domain.report.entity.ReportGenerationJob;
import com.mumeom.backend.domain.report.entity.TripReport;

import java.util.Optional;

public interface TripReportService {

    /** 항상 202: 생성은 비동기다. 이미 진행 중인 작업이 있으면 그 작업을 그대로 반환한다(멱등). */
    ReportGenerationJob requestGeneration(String userId, String tripId);

    Optional<TripReport> getReport(String userId, String tripId);
}
