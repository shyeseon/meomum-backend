package com.mumeom.backend.domain.record.service;

import com.mumeom.backend.domain.record.dto.RecordScoreRequest;
import com.mumeom.backend.domain.record.entity.TripRecord;

import java.util.List;

public interface TripRecordService {

    TripRecord record(String userId, String tripId, RecordScoreRequest request);

    List<TripRecord> getByTrip(String userId, String tripId);
}
