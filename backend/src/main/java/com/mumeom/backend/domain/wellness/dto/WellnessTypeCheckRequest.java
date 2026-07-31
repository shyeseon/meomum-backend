package com.mumeom.backend.domain.wellness.dto;

import jakarta.validation.constraints.NotEmpty;

import java.util.List;

/**
 * 8문항 선택형 응답. 가중치는 서버(scoring_config)에만 있으므로 클라이언트는 선택한 optionCode만 보낸다.
 */
public record WellnessTypeCheckRequest(@NotEmpty List<Answer> answers) {

    public record Answer(String questionCode, String selectedOptionCode) {
    }
}
