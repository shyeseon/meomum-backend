package com.mumeom.backend.domain.survey.entity;

import lombok.Getter;

@Getter
public class SurveyDefinition {

    private final String surveyId;
    private final String surveyKind;
    private final String surveyPhase;
    private final String version;
    private final String scoringVersion;
    private final String scoringConfigJson;
    private final String status;

    public SurveyDefinition(String surveyId, String surveyKind, String surveyPhase, String version,
                             String scoringVersion, String scoringConfigJson, String status) {
        this.surveyId = surveyId;
        this.surveyKind = surveyKind;
        this.surveyPhase = surveyPhase;
        this.version = version;
        this.scoringVersion = scoringVersion;
        this.scoringConfigJson = scoringConfigJson;
        this.status = status;
    }
}
