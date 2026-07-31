package com.mumeom.backend.domain.wellness.service;

import com.mumeom.backend.domain.wellness.dto.WellnessTypeCheckRequest;
import com.mumeom.backend.domain.wellness.entity.WellnessTypeResult;

public interface WellnessTypeService {

    /** 채점은 서버 전용(scoring_config). 재검사 시 이전 결과는 is_current=false로 내리고 이력을 보존한다. */
    WellnessTypeResult submitCheck(String userId, WellnessTypeCheckRequest request);

    WellnessTypeResult getCurrentResult(String userId);
}
