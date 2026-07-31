package com.mumeom.backend.domain.survey.service.impl;

import com.mumeom.backend.common.id.Ulid;
import com.mumeom.backend.domain.survey.dto.TripSurveySubmitRequest;
import com.mumeom.backend.domain.survey.entity.TripSurveyAnswer;
import com.mumeom.backend.domain.survey.entity.TripSurveyResponse;
import com.mumeom.backend.domain.survey.mapper.TripSurveyResponseMapper;
import com.mumeom.backend.domain.survey.service.TripSurveyService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

@Service
public class TripSurveyServiceImpl implements TripSurveyService {

    private final TripSurveyResponseMapper tripSurveyResponseMapper;

    public TripSurveyServiceImpl(TripSurveyResponseMapper tripSurveyResponseMapper) {
        this.tripSurveyResponseMapper = tripSurveyResponseMapper;
    }

    @Override
    @Transactional
    public TripSurveyResponse submit(String userId, String tripId, TripSurveySubmitRequest request) {
        // TODO: survey_definitions(TRIP_HEALING, request.surveyPhase()) 로드 후 차원별 채점.
        // docs/SURVEY_RULES.md 확정 전까지 원응답만 저장하고 차원 점수는 null로 둔다(ck_tsr_phase_score 제약 참고).
        String responseId = Ulid.generate();
        boolean isBefore = "BEFORE".equals(request.surveyPhase());
        BigDecimal placeholder = BigDecimal.valueOf(50);

        TripSurveyResponse response = new TripSurveyResponse(
                responseId, userId, tripId, "PENDING_SURVEY_ID", request.surveyPhase(), "v0", "v0",
                isBefore ? placeholder : null,
                isBefore ? null : placeholder,
                isBefore ? null : placeholder,
                isBefore ? null : placeholder,
                null, null, "[]", Instant.now());
        tripSurveyResponseMapper.insert(response);

        for (TripSurveySubmitRequest.AnswerInput answer : request.answers()) {
            tripSurveyResponseMapper.insertAnswer(new TripSurveyAnswer(
                    Ulid.generate(), responseId, userId, tripId, answer.questionCode(),
                    answer.dimensionCode(), answer.answerValue(), "v0", Instant.now()));
        }
        return response;
    }

    @Override
    public List<TripSurveyResponse> getByTrip(String userId, String tripId) {
        return tripSurveyResponseMapper.findByTrip(tripId);
    }
}
