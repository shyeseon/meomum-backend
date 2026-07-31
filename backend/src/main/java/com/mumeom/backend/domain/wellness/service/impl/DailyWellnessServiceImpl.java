package com.mumeom.backend.domain.wellness.service.impl;

import com.mumeom.backend.common.id.Ulid;
import com.mumeom.backend.domain.wellness.dto.DailyWellnessRequest;
import com.mumeom.backend.domain.wellness.entity.DailyWellness;
import com.mumeom.backend.domain.wellness.mapper.DailyWellnessMapper;
import com.mumeom.backend.domain.wellness.service.DailyWellnessService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

@Service
public class DailyWellnessServiceImpl implements DailyWellnessService {

    private final DailyWellnessMapper dailyWellnessMapper;

    public DailyWellnessServiceImpl(DailyWellnessMapper dailyWellnessMapper) {
        this.dailyWellnessMapper = dailyWellnessMapper;
    }

    @Override
    @Transactional
    public void upsertToday(String userId, DailyWellnessRequest request) {
        DailyWellness entity = new DailyWellness(
                Ulid.generate(), userId, LocalDate.now(),
                request.scoreBodyRelaxation(), request.scoreMentalCalm(),
                request.scoreVitality(), request.scoreRecoverySense(),
                request.mainEmotion(), request.memo(), "v1", Instant.now(), null);
        dailyWellnessMapper.upsert(entity);
    }

    @Override
    public List<DailyWellness> getRecent(String userId, int limit) {
        return dailyWellnessMapper.findRecentByUser(userId, limit);
    }
}
