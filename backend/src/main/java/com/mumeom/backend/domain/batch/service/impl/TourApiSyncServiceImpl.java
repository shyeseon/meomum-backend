package com.mumeom.backend.domain.batch.service.impl;

import com.mumeom.backend.common.id.Ulid;
import com.mumeom.backend.domain.batch.dto.SyncResultResponse;
import com.mumeom.backend.domain.batch.entity.ApiSyncLog;
import com.mumeom.backend.domain.batch.mapper.ApiSyncLogMapper;
import com.mumeom.backend.domain.batch.service.ProgramParsingService;
import com.mumeom.backend.domain.batch.service.TourApiSyncService;
import com.mumeom.backend.domain.catalog.mapper.FacilityMapper;
import com.mumeom.backend.domain.catalog.mapper.ProgramMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

/**
 * 한국관광공사 TourAPI 웰니스 관광 정보 동기화(174개소).
 * TODO: 실제 HTTP 클라이언트(RestClient/WebClient) 연동은 TOUR_API_KEY 발급 후 구현한다.
 * 지금은 배치 흐름(로그 기록·mapper 연동 지점)만 갖춘 스켈레톤이다.
 */
@Service
public class TourApiSyncServiceImpl implements TourApiSyncService {

    private final FacilityMapper facilityMapper;
    private final ProgramMapper programMapper;
    private final ProgramParsingService programParsingService;
    private final ApiSyncLogMapper apiSyncLogMapper;
    private final String tourApiServiceKey;

    public TourApiSyncServiceImpl(FacilityMapper facilityMapper, ProgramMapper programMapper,
                                   ProgramParsingService programParsingService, ApiSyncLogMapper apiSyncLogMapper,
                                   @Value("${mumeom.tour-api.service-key:}") String tourApiServiceKey) {
        this.facilityMapper = facilityMapper;
        this.programMapper = programMapper;
        this.programParsingService = programParsingService;
        this.apiSyncLogMapper = apiSyncLogMapper;
        this.tourApiServiceKey = tourApiServiceKey;
    }

    @Override
    @Transactional
    public SyncResultResponse syncFacilityList() {
        Instant startedAt = Instant.now();
        // TODO: TourAPI LIST 호출 → facilityMapper.upsertFromApi(...) 반복 호출
        int total = 0;
        apiSyncLogMapper.insert(new ApiSyncLog(Ulid.generate(), "LIST", total, 0, 0, 0, 0,
                "SUCCESS", null, startedAt, Instant.now()));
        return new SyncResultResponse("LIST", total, 0, 0, 0);
    }

    @Override
    @Transactional
    public SyncResultResponse syncFacilityDetail() {
        Instant startedAt = Instant.now();
        // TODO: TourAPI DETAIL_INTRO/DETAIL_COMMON 호출 → facilityMapper.upsertFromApi(...)
        int total = 0;
        apiSyncLogMapper.insert(new ApiSyncLog(Ulid.generate(), "DETAIL_INTRO", total, 0, 0, 0, 0,
                "SUCCESS", null, startedAt, Instant.now()));
        return new SyncResultResponse("DETAIL_INTRO", total, 0, 0, 0);
    }

    @Override
    @Transactional
    public SyncResultResponse parsePrograms() {
        Instant startedAt = Instant.now();
        // TODO: facilities.exp_guide_raw 전체 순회 → programParsingService.parse(...) → programMapper.upsertBySourceKey(...)
        // parse_confidence < 0.7 인 후보는 검수 큐로 보내고 VERIFIED 전까지 노출하지 않는다.
        int total = 0;
        apiSyncLogMapper.insert(new ApiSyncLog(Ulid.generate(), "PARSE_PROGRAM", total, 0, 0, 0, 0,
                "SUCCESS", null, startedAt, Instant.now()));
        return new SyncResultResponse("PARSE_PROGRAM", total, 0, 0, 0);
    }
}
