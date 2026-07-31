package com.mumeom.backend.domain.survey.mapper;

import com.mumeom.backend.domain.survey.entity.TripSurveyAnswer;
import com.mumeom.backend.domain.survey.entity.TripSurveyResponse;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Optional;

@Mapper
public interface TripSurveyResponseMapper {

    void insert(TripSurveyResponse response);

    void insertAnswer(TripSurveyAnswer answer);

    Optional<TripSurveyResponse> findByTripAndPhase(@Param("tripId") String tripId, @Param("surveyPhase") String surveyPhase);

    List<TripSurveyResponse> findByTrip(@Param("tripId") String tripId);
}
