package com.mumeom.backend.domain.wellness.dto;

import com.mumeom.backend.domain.wellness.entity.WellnessTypeResult;

import java.math.BigDecimal;

public record WellnessTypeResultResponse(
        String wellnessType,
        BigDecimal scoreForest,
        BigDecimal scoreWater,
        BigDecimal scoreInner,
        BigDecimal scoreActivity,
        String disclaimer
) {
    private static final String DISCLAIMER = "이 결과는 의료적·심리학적 진단이 아닌, 자기보고 기반의 회복 선호 참고 정보입니다.";

    public static WellnessTypeResultResponse from(WellnessTypeResult result) {
        return new WellnessTypeResultResponse(
                result.getWellnessType(), result.getScoreForest(), result.getScoreWater(),
                result.getScoreInner(), result.getScoreActivity(), DISCLAIMER);
    }
}
