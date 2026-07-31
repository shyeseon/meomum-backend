package com.mumeom.backend.domain.record.service;

import com.mumeom.backend.domain.record.dto.RecordScoreRequest;
import com.mumeom.backend.domain.record.entity.CourseRecord;

import java.util.List;

public interface CourseRecordService {

    CourseRecord record(String userId, String tripId, String itineraryItemId, RecordScoreRequest request);

    List<CourseRecord> getByTrip(String userId, String tripId);
}
