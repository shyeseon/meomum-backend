package com.mumeom.backend.domain.survey.mapper;

import com.mumeom.backend.domain.survey.entity.SurveyDefinition;
import com.mumeom.backend.domain.survey.entity.SurveyQuestion;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Optional;

@Mapper
public interface SurveyDefinitionMapper {

    Optional<SurveyDefinition> findActive(@Param("surveyKind") String surveyKind, @Param("surveyPhase") String surveyPhase);

    List<SurveyQuestion> findQuestions(@Param("surveyId") String surveyId);
}
