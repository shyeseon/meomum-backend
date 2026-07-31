package com.mumeom.backend.domain.wellness.service.impl;

import com.mumeom.backend.common.exception.BusinessException;
import com.mumeom.backend.common.exception.ErrorCode;
import com.mumeom.backend.common.id.Ulid;
import com.mumeom.backend.domain.wellness.dto.WellnessTypeCheckRequest;
import com.mumeom.backend.domain.wellness.entity.WellnessTypeResult;
import com.mumeom.backend.domain.wellness.mapper.WellnessTypeResultMapper;
import com.mumeom.backend.domain.wellness.service.WellnessTypeService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;

@Service
public class WellnessTypeServiceImpl implements WellnessTypeService {

    private final WellnessTypeResultMapper wellnessTypeResultMapper;

    public WellnessTypeServiceImpl(WellnessTypeResultMapper wellnessTypeResultMapper) {
        this.wellnessTypeResultMapper = wellnessTypeResultMapper;
    }

    @Override
    @Transactional
    public WellnessTypeResult submitCheck(String userId, WellnessTypeCheckRequest request) {
        // TODO: survey_definitions(WELLNESS_TYPE, ACTIVE).scoring_config 로드 후 4유형 채점.
        // docs/SURVEY_RULES.md 확정 전까지는 스켈레톤으로 균등 점수를 임시 반환한다.
        BigDecimal placeholder = BigDecimal.ZERO;
        WellnessTypeResult result = new WellnessTypeResult(
                Ulid.generate(), userId, "PENDING_SURVEY_ID", "FOREST",
                placeholder, placeholder, placeholder, placeholder,
                "[]", null, "v0", "v0", true, Instant.now());

        wellnessTypeResultMapper.clearCurrent(userId);
        wellnessTypeResultMapper.insert(result);
        return result;
    }

    @Override
    public WellnessTypeResult getCurrentResult(String userId) {
        return wellnessTypeResultMapper.findCurrent(userId)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND, "웰니스 유형 검사 결과가 없습니다."));
    }
}
