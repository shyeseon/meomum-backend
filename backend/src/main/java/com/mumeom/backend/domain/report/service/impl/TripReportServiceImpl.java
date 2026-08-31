package com.mumeom.backend.domain.report.service.impl;

import com.mumeom.backend.common.exception.BusinessException;
import com.mumeom.backend.common.exception.ErrorCode;
import com.mumeom.backend.common.id.Ulid;
import com.mumeom.backend.domain.report.entity.ReportGenerationJob;
import com.mumeom.backend.domain.report.entity.TripReport;
import com.mumeom.backend.domain.report.mapper.ReportGenerationJobMapper;
import com.mumeom.backend.domain.report.mapper.TripReportMapper;
import com.mumeom.backend.domain.report.service.TripReportService;
import com.mumeom.backend.domain.trip.mapper.TripMapper;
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
    private final TripMapper tripMapper;

    public TripReportServiceImpl(ReportGenerationJobMapper jobMapper, TripReportMapper tripReportMapper,
                                  TripMapper tripMapper) {
        this.jobMapper = jobMapper;
        this.tripReportMapper = tripReportMapper;
        this.tripMapper = tripMapper;
    }

    @Override
    @Transactional
    public ReportGenerationJob requestGeneration(String userId, String tripId) {
        // tripId가 잘못됐거나(예: 프론트 버그로 "undefined" 문자열) 다른 사용자의 여행이면 여기서 막는다.
        // 안 막으면 report_generation_jobs의 FK 위반으로 500이 그대로 새 나간다.
        tripMapper.findByIdForUser(tripId, userId)
                .orElseThrow(() -> new BusinessException(ErrorCode.TRIP_NOT_FOUND));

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
        // 여행 소유자 확인 — 안 하면 tripId만 알면 남의 리포트를 조회할 수 있다.
        tripMapper.findByIdForUser(tripId, userId)
                .orElseThrow(() -> new BusinessException(ErrorCode.TRIP_NOT_FOUND));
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
