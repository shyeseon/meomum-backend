package com.mumeom.backend.domain.survey.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;

import java.util.List;

public record TripSurveySubmitRequest(@NotBlank String surveyPhase, @NotEmpty List<AnswerInput> answers) {

    public record AnswerInput(String questionCode, String dimensionCode, short answerValue) {
    }
}
