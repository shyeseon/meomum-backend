package com.mumeom.backend.domain.batch.service;

import com.mumeom.backend.domain.batch.dto.SyncResultResponse;

public interface WellnessClassificationService {

    /**
     * is_type_confirmed=false인 활성 시설을 LLM으로 분류해 wellness_type을 채운다.
     * 신뢰도가 낮으면 확정하지 않고 다음 배치로 넘긴다(사람이 수작업으로 확정할 수도 있다).
     */
    SyncResultResponse classifyUnconfirmed();
}
