package com.mumeom.backend.domain.survey.service;

import com.mumeom.backend.domain.survey.dto.TripSurveySubmitRequest;
import com.mumeom.backend.domain.survey.entity.TripSurveyResponse;

import java.util.List;

public interface TripSurveyService {

    /** BEFORE=기대회복 4문항, AFTER=몰입/교류/회상 9문항. 채점은 서버 전용. */
    TripSurveyResponse submit(String userId, String tripId, TripSurveySubmitRequest request);

    List<TripSurveyResponse> getByTrip(String userId, String tripId);
}
