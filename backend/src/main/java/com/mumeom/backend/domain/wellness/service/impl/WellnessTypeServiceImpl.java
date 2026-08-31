package com.mumeom.backend.domain.wellness.service.impl;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.mumeom.backend.common.exception.BusinessException;
import com.mumeom.backend.common.exception.ErrorCode;
import com.mumeom.backend.common.id.Ulid;
import com.mumeom.backend.domain.survey.entity.SurveyDefinition;
import com.mumeom.backend.domain.survey.entity.SurveyQuestion;
import com.mumeom.backend.domain.survey.mapper.SurveyDefinitionMapper;
import com.mumeom.backend.domain.wellness.dto.WellnessQuestionResponse;
import com.mumeom.backend.domain.wellness.dto.WellnessQuestionResponse.OptionDto;
import com.mumeom.backend.domain.wellness.dto.WellnessTypeCheckRequest;
import com.mumeom.backend.domain.wellness.entity.WellnessTypeResult;
import com.mumeom.backend.domain.wellness.mapper.WellnessTypeResultMapper;
import com.mumeom.backend.domain.wellness.service.WellnessTypeService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 채점 규칙은 docs/SURVEY_RULES.md 1장("웰니스 유형(8문항)")을 그대로 구현한다.
 * 가중치·최대점수는 코드에 두지 않고 survey_definitions.scoring_config(jsonb)에서 읽는다 — 규칙이
 * 바뀌면 새 버전(survey_id/scoring_version)을 추가할 뿐 이 코드는 손대지 않는다.
 */
@Service
public class WellnessTypeServiceImpl implements WellnessTypeService {

    private static final String SURVEY_KIND = "WELLNESS_TYPE";
    private static final String SENSORY_DIMENSION = "SENSORY";
    private static final List<WellnessType> TYPES = List.of(WellnessType.values());

    private static final ObjectMapper MAPPER = new ObjectMapper();

    private final WellnessTypeResultMapper wellnessTypeResultMapper;
    private final SurveyDefinitionMapper surveyDefinitionMapper;

    public WellnessTypeServiceImpl(WellnessTypeResultMapper wellnessTypeResultMapper,
                                    SurveyDefinitionMapper surveyDefinitionMapper) {
        this.wellnessTypeResultMapper = wellnessTypeResultMapper;
        this.surveyDefinitionMapper = surveyDefinitionMapper;
    }

    @Override
    public List<WellnessQuestionResponse> getQuestions() {
        return findQuestions(findActiveSurvey()).stream()
                .map(WellnessQuestionResponse::from)
                .toList();
    }

    @Override
    @Transactional
    public WellnessTypeResult submitCheck(String userId, WellnessTypeCheckRequest request) {
        SurveyDefinition survey = findActiveSurvey();
        List<SurveyQuestion> questions = findQuestions(survey);
        Map<String, SurveyQuestion> questionByCode = new HashMap<>();
        questions.forEach(q -> questionByCode.put(q.getQuestionCode(), q));

        if (request.answers().size() != questions.size()
                || request.answers().stream().map(WellnessTypeCheckRequest.Answer::questionCode).distinct().count() != questions.size()) {
            throw new BusinessException(ErrorCode.INVALID_INPUT, "모든 문항에 하나씩 답해야 합니다.");
        }

        ScoringConfig config = parseScoringConfig(survey.getScoringConfigJson());

        // 원점수 누적. 이중 유형 선택지는 주유형 전액 + 부유형 subTypeRatio배.
        // tieBreaker(SENSORY_PREFERENCE)를 위해 감각·선호 문항(dimension_code=SENSORY) 원점수도 따로 쌓는다.
        Map<WellnessType, BigDecimal> raw = new EnumMap<>(WellnessType.class);
        Map<WellnessType, BigDecimal> sensoryRaw = new EnumMap<>(WellnessType.class);
        for (WellnessType type : WellnessType.values()) {
            raw.put(type, BigDecimal.ZERO);
            sensoryRaw.put(type, BigDecimal.ZERO);
        }

        for (WellnessTypeCheckRequest.Answer answer : request.answers()) {
            SurveyQuestion question = questionByCode.get(answer.questionCode());
            if (question == null) {
                throw new BusinessException(ErrorCode.INVALID_INPUT, "알 수 없는 문항입니다: " + answer.questionCode());
            }
            OptionDto option = findOption(question, answer.selectedOptionCode());
            boolean isSensory = SENSORY_DIMENSION.equals(question.getDimensionCode());

            addScore(raw, WellnessType.valueOf(option.typeCode()), config.score());
            if (isSensory) addScore(sensoryRaw, WellnessType.valueOf(option.typeCode()), config.score());
            if (option.subTypeCode() != null) {
                BigDecimal subScore = config.score().multiply(config.subTypeRatio());
                addScore(raw, WellnessType.valueOf(option.subTypeCode()), subScore);
                if (isSensory) addScore(sensoryRaw, WellnessType.valueOf(option.subTypeCode()), subScore);
            }
        }

        // 정규화 — 유형별 최대 획득 가능 점수가 다르므로 필수(docs/SURVEY_RULES.md 194~205번째 줄).
        Map<WellnessType, BigDecimal> normalized = new EnumMap<>(WellnessType.class);
        for (WellnessType type : WellnessType.values()) {
            BigDecimal maxScore = config.maxScore(type);
            normalized.put(type, raw.get(type)
                    .divide(maxScore, 6, RoundingMode.HALF_UP)
                    .multiply(BigDecimal.valueOf(100))
                    .setScale(2, RoundingMode.HALF_UP));
        }

        WellnessType winner = pickWinner(normalized, sensoryRaw);

        WellnessTypeResult result = new WellnessTypeResult(
                Ulid.generate(), userId, survey.getSurveyId(), winner.name(),
                normalized.get(WellnessType.FOREST), normalized.get(WellnessType.WATER),
                normalized.get(WellnessType.INNER), normalized.get(WellnessType.ACTIVITY),
                toJson(request.answers()), toJson(new ScoreDetails(raw, normalized)),
                survey.getVersion(), survey.getScoringVersion(), true, Instant.now());

        wellnessTypeResultMapper.clearCurrent(userId);
        wellnessTypeResultMapper.insert(result);
        return result;
    }

    @Override
    public WellnessTypeResult getCurrentResult(String userId) {
        return wellnessTypeResultMapper.findCurrent(userId)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND, "웰니스 유형 검사 결과가 없습니다."));
    }

    private SurveyDefinition findActiveSurvey() {
        return surveyDefinitionMapper.findActive(SURVEY_KIND, null)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND, "웰니스 유형 검사 문항을 찾을 수 없습니다."));
    }

    private List<SurveyQuestion> findQuestions(SurveyDefinition survey) {
        return surveyDefinitionMapper.findQuestions(survey.getSurveyId());
    }

    private OptionDto findOption(SurveyQuestion question, String selectedOptionCode) {
        try {
            OptionDto[] options = MAPPER.readValue(question.getOptionsJson(), OptionDto[].class);
            for (OptionDto option : options) {
                if (option.optionCode().equals(selectedOptionCode)) return option;
            }
        } catch (Exception e) {
            throw new BusinessException(ErrorCode.INTERNAL_ERROR, "웰니스 문항 선택지를 읽지 못했습니다.");
        }
        throw new BusinessException(ErrorCode.INVALID_INPUT,
                "알 수 없는 선택지입니다: " + question.getQuestionCode() + "/" + selectedOptionCode);
    }

    /** 동점이면 감각·선호 문항(Q5~Q8) 원점수가 높은 유형을 우선한다(docs/SURVEY_RULES.md "동점 처리"). */
    private WellnessType pickWinner(Map<WellnessType, BigDecimal> normalized, Map<WellnessType, BigDecimal> sensoryRaw) {
        BigDecimal best = TYPES.stream().map(normalized::get).max(BigDecimal::compareTo).orElseThrow();
        return TYPES.stream()
                .filter(type -> normalized.get(type).compareTo(best) == 0)
                .max((a, b) -> sensoryRaw.get(a).compareTo(sensoryRaw.get(b)))
                .orElseThrow();
    }

    private void addScore(Map<WellnessType, BigDecimal> scores, WellnessType type, BigDecimal amount) {
        scores.merge(type, amount, BigDecimal::add);
    }

    private String toJson(Object value) {
        try {
            return MAPPER.writeValueAsString(value);
        } catch (Exception e) {
            throw new BusinessException(ErrorCode.INTERNAL_ERROR, "채점 결과를 저장하지 못했습니다.");
        }
    }

    private ScoringConfig parseScoringConfig(String scoringConfigJson) {
        try {
            return MAPPER.readValue(scoringConfigJson, ScoringConfig.class);
        } catch (Exception e) {
            throw new BusinessException(ErrorCode.INTERNAL_ERROR, "웰니스 채점 설정을 읽지 못했습니다.");
        }
    }

    private enum WellnessType { FOREST, WATER, INNER, ACTIVITY }

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record ScoringConfig(BigDecimal score, BigDecimal subTypeRatio, Map<String, BigDecimal> maxScore, String tieBreaker) {
        BigDecimal maxScore(WellnessType type) {
            BigDecimal value = maxScore.get(type.name());
            if (value == null) {
                throw new BusinessException(ErrorCode.INTERNAL_ERROR, "웰니스 채점 설정에 " + type + " maxScore가 없습니다.");
            }
            return value;
        }
    }

    private record ScoreDetails(Map<WellnessType, BigDecimal> raw, Map<WellnessType, BigDecimal> normalized) {
    }
}
