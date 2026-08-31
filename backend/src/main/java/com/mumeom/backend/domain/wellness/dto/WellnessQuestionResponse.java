package com.mumeom.backend.domain.wellness.dto;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.mumeom.backend.common.exception.BusinessException;
import com.mumeom.backend.common.exception.ErrorCode;
import com.mumeom.backend.domain.survey.entity.SurveyQuestion;

import java.util.List;

/** 웰니스 유형 검사 문항. 선택지(options_json)는 survey_questions에만 저장되고 채점 가중치는 노출하지 않는다. */
public record WellnessQuestionResponse(String questionCode, String text, List<OptionDto> options) {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    /** subTypeCode는 이중 매핑 선택지("숲/물"처럼 주+부유형을 함께 갖는 선택지)에만 존재한다. 가중치(subTypeRatio 등)는 노출하지 않는다. */
    public record OptionDto(String optionCode, String text, String typeCode, String subTypeCode) {
    }

    public static WellnessQuestionResponse from(SurveyQuestion question) {
        try {
            OptionDto[] options = MAPPER.readValue(question.getOptionsJson(), OptionDto[].class);
            return new WellnessQuestionResponse(question.getQuestionCode(), question.getQuestionText(), List.of(options));
        } catch (Exception e) {
            throw new BusinessException(ErrorCode.INTERNAL_ERROR, "웰니스 문항 선택지를 읽지 못했습니다.");
        }
    }
}
