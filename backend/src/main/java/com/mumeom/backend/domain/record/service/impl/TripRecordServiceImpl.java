package com.mumeom.backend.domain.record.service.impl;

import com.mumeom.backend.common.id.Ulid;
import com.mumeom.backend.domain.record.dto.RecordScoreRequest;
import com.mumeom.backend.domain.record.entity.TripRecord;
import com.mumeom.backend.domain.record.mapper.TripRecordMapper;
import com.mumeom.backend.domain.record.service.TripRecordService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Service
public class TripRecordServiceImpl implements TripRecordService {

    private final TripRecordMapper tripRecordMapper;

    public TripRecordServiceImpl(TripRecordMapper tripRecordMapper) {
        this.tripRecordMapper = tripRecordMapper;
    }

    @Override
    @Transactional
    public TripRecord record(String userId, String tripId, RecordScoreRequest request) {
        TripRecord record = new TripRecord(Ulid.generate(), userId, tripId, request.recordPhase(),
                request.scoreBodyRelaxation(), request.scoreMentalCalm(), request.scoreVitality(),
                request.scoreRecoverySense(), request.photoLocalKey(), request.memo(), "v1", Instant.now());
        tripRecordMapper.insert(record);
        return record;
    }

    @Override
    public List<TripRecord> getByTrip(String userId, String tripId) {
        // 상태 점수는 민감 정보라 타인 여행 ID로 조회해도 본인 기록만 내려준다.
        return tripRecordMapper.findByTrip(tripId).stream()
                .filter(record -> userId.equals(record.getUserId()))
                .toList();
    }
}
