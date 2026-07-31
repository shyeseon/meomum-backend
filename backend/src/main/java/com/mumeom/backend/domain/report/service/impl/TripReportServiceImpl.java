package com.mumeom.backend.domain.report.service.impl;

import com.mumeom.backend.common.id.Ulid;
import com.mumeom.backend.domain.report.entity.ReportGenerationJob;
import com.mumeom.backend.domain.report.entity.TripReport;
import com.mumeom.backend.domain.report.mapper.ReportGenerationJobMapper;
import com.mumeom.backend.domain.report.mapper.TripReportMapper;
import com.mumeom.backend.domain.report.service.TripReportService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Optional;

@Service
public class TripReportServiceImpl implements TripReportService {

    private final ReportGenerationJobMapper jobMapper;
    private final TripReportMapper tripReportMapper;

    public TripReportServiceImpl(ReportGenerationJobMapper jobMapper, TripReportMapper tripReportMapper) {
        this.jobMapper = jobMapper;
        this.tripReportMapper = tripReportMapper;
    }

    @Override
    @Transactional
    public ReportGenerationJob requestGeneration(String userId, String tripId) {
        Optional<ReportGenerationJob> active = jobMapper.findActiveByTrip(tripId);
        if (active.isPresent()) {
            return active.get();
        }
        // TODO: computed_json 입력(코스/여행 전후 기록, 설문 결과)을 모아 해시화 — 동일 입력 재요청 시 멱등 처리.
        String inputHash = sha256(tripId + ":" + System.currentTimeMillis());
        ReportGenerationJob job = ReportGenerationJob.newRequest(Ulid.generate(), tripId, userId, inputHash);
        jobMapper.insert(job);
        return job;
    }

    @Override
    public Optional<TripReport> getReport(String userId, String tripId) {
        // 재조회는 저장본만 반환한다 (재생성하지 않음).
        return tripReportMapper.findByTrip(tripId);
    }

    private static String sha256(String value) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
