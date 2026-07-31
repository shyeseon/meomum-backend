package com.mumeom.backend.domain.record.service.impl;

import com.mumeom.backend.common.id.Ulid;
import com.mumeom.backend.domain.record.dto.RecordScoreRequest;
import com.mumeom.backend.domain.record.entity.CourseRecord;
import com.mumeom.backend.domain.record.mapper.CourseRecordMapper;
import com.mumeom.backend.domain.record.service.CourseRecordService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Service
public class CourseRecordServiceImpl implements CourseRecordService {

    private final CourseRecordMapper courseRecordMapper;

    public CourseRecordServiceImpl(CourseRecordMapper courseRecordMapper) {
        this.courseRecordMapper = courseRecordMapper;
    }

    @Override
    @Transactional
    public CourseRecord record(String userId, String tripId, String itineraryItemId, RecordScoreRequest request) {
        String recordId = Ulid.generate();
        CourseRecord record = new CourseRecord(recordId, userId, tripId, itineraryItemId, request.recordPhase(),
                request.scoreBodyRelaxation(), request.scoreMentalCalm(), request.scoreVitality(),
                request.scoreRecoverySense(), request.photoLocalKey(), request.memo(), "v1", Instant.now());
        courseRecordMapper.insert(record);
        if (request.emotionTagCodes() != null) {
            request.emotionTagCodes().forEach(tag -> courseRecordMapper.insertEmotionTag(recordId, tag));
        }
        return record;
    }

    @Override
    public List<CourseRecord> getByTrip(String userId, String tripId) {
        return courseRecordMapper.findByTrip(tripId);
    }
}
