package com.mumeom.backend.domain.wellness.service;

import com.mumeom.backend.domain.wellness.dto.DailyWellnessRequest;
import com.mumeom.backend.domain.wellness.entity.DailyWellness;

import java.util.List;

public interface DailyWellnessService {

    void upsertToday(String userId, DailyWellnessRequest request);

    List<DailyWellness> getRecent(String userId, int limit);
}
