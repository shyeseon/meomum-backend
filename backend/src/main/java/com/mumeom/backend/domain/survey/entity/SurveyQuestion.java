package com.mumeom.backend.domain.survey.entity;

import lombok.Getter;

@Getter
public class SurveyQuestion {

    private final String questionId;
    private final String surveyId;
    private final String questionCode;
    private final String dimensionCode;
    private final String questionText;
    private final short scaleMin;
    private final short scaleMax;
    private final String optionsJson;
    private final int displayOrder;

    public SurveyQuestion(String questionId, String surveyId, String questionCode, String dimensionCode,
                           String questionText, short scaleMin, short scaleMax, String optionsJson, int displayOrder) {
        this.questionId = questionId;
        this.surveyId = surveyId;
        this.questionCode = questionCode;
        this.dimensionCode = dimensionCode;
        this.questionText = questionText;
        this.scaleMin = scaleMin;
        this.scaleMax = scaleMax;
        this.optionsJson = optionsJson;
        this.displayOrder = displayOrder;
    }
}
