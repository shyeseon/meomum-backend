package com.mumeom.backend.domain.recommendation.service.impl;

import com.mumeom.backend.domain.catalog.entity.Facility;
import com.mumeom.backend.domain.catalog.entity.Program;
import com.mumeom.backend.domain.catalog.service.FacilityService;
import com.mumeom.backend.domain.catalog.service.ProgramService;
import com.mumeom.backend.domain.recommendation.dto.RecommendationResponse;
import com.mumeom.backend.domain.recommendation.service.RecommendationService;
import com.mumeom.backend.domain.wellness.entity.WellnessTypeResult;
import com.mumeom.backend.domain.wellness.service.WellnessTypeService;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Comparator;
import java.util.List;

/**
 * 규칙 기반 추천. LLM을 호출하지 않는다.
 *
 * 승자 유형 하나로만 시설을 필터링하면, 승자가 같은 두 사용자가 부유형 점수(2~4위 유형)가 서로 달라도
 * 완전히 같은 추천을 받는다 — 개인화가 안 된다. 그래서 승자 유형으로 좁히지 않고 4유형 전체를 아우르는
 * 넓은 후보군을 가져온 뒤, 시설마다 "그 시설의 유형이 이 사용자에게 갖는 점수 비중"으로 순위를 매긴다.
 * matchPercent는 여전히 "당신에게 딱 맞는" 진단이 아니라 참고용 비중일 뿐이다(AGENTS.md).
 */
@Service
public class RecommendationServiceImpl implements RecommendationService {

    private static final BigDecimal FALLBACK_MATCH_PERCENT = BigDecimal.valueOf(25);
    private static final int HUNDRED = 100;
    /** 승자 유형만으로는 부유형 차이를 반영할 수 없어, 랭킹 전에 더 넓은 후보군을 모은다. */
    private static final int CANDIDATE_POOL_MULTIPLIER = 5;

    private final WellnessTypeService wellnessTypeService;
    private final FacilityService facilityService;
    private final ProgramService programService;

    public RecommendationServiceImpl(WellnessTypeService wellnessTypeService, FacilityService facilityService,
                                      ProgramService programService) {
        this.wellnessTypeService = wellnessTypeService;
        this.facilityService = facilityService;
        this.programService = programService;
    }

    @Override
    public List<RecommendationResponse> recommend(String userId, int size) {
        WellnessTypeResult result = wellnessTypeService.getCurrentResult(userId);

        List<Facility> candidates = facilityService.search(null, null, 0, size * CANDIDATE_POOL_MULTIPLIER);

        return candidates.stream()
                .map(facility -> new ScoredFacility(facility, matchPercentOf(result, facility.getWellnessType())))
                .sorted(Comparator.comparingInt(ScoredFacility::matchPercent).reversed())
                .limit(size)
                .map(scored -> toResponse(scored.facility(), scored.matchPercent()))
                .toList();
    }

    private record ScoredFacility(Facility facility, int matchPercent) {
    }

    private RecommendationResponse toResponse(Facility facility, int matchPercent) {
        List<Program> programs = programService.getSelectableByFacility(facility.getFacilityId());
        Program top = programs.isEmpty() ? null : programs.get(0);
        return new RecommendationResponse(
                facility.getFacilityId(), facility.getFacilityName(), facility.getWellnessType(),
                facility.getBaseAddr(), facility.getFirstImage(), facility.isGovCertified(), matchPercent,
                top == null ? null : top.getProgramId(),
                top == null ? null : top.getProgramName(),
                top == null ? null : top.getDurationType(),
                top == null ? null : top.getDurationMin(),
                top == null ? null : top.getPriceText());
    }

    /** facilityType은 추천 대상 시설의 큐레이션 유형이다 — 사용자의 승자 유형이 아니라, 이 시설이 사용자 점수에서 몇 %를 차지하는지를 구한다. */
    private int matchPercentOf(WellnessTypeResult result, String facilityType) {
        // 유형이 비어있는 시설(데이터 정합성 문제로 wellness_type이 NULL인 경우)은 switch가 곧바로
        // NPE를 던지므로, 매칭 비중을 알 수 없는 경우로 취급해 기본값을 준다.
        if (facilityType == null) {
            return FALLBACK_MATCH_PERCENT.intValue();
        }
        BigDecimal total = nullToZero(result.getScoreForest())
                .add(nullToZero(result.getScoreWater()))
                .add(nullToZero(result.getScoreInner()))
                .add(nullToZero(result.getScoreActivity()));
        if (total.compareTo(BigDecimal.ZERO) <= 0) {
            return FALLBACK_MATCH_PERCENT.intValue();
        }
        BigDecimal scoreForType = switch (facilityType) {
            case "FOREST" -> result.getScoreForest();
            case "WATER" -> result.getScoreWater();
            case "INNER" -> result.getScoreInner();
            case "ACTIVITY" -> result.getScoreActivity();
            default -> BigDecimal.ZERO;
        };
        return nullToZero(scoreForType)
                .divide(total, 4, RoundingMode.HALF_UP)
                .multiply(BigDecimal.valueOf(HUNDRED))
                .setScale(0, RoundingMode.HALF_UP)
                .intValue();
    }

    private static BigDecimal nullToZero(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }
}
