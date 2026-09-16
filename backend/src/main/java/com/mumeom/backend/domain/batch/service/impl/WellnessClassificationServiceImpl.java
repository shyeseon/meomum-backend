package com.mumeom.backend.domain.batch.service.impl;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.mumeom.backend.common.id.Ulid;
import com.mumeom.backend.domain.batch.dto.SyncResultResponse;
import com.mumeom.backend.domain.batch.entity.ApiSyncLog;
import com.mumeom.backend.domain.batch.mapper.ApiSyncLogMapper;
import com.mumeom.backend.domain.batch.service.WellnessClassificationService;
import com.mumeom.backend.domain.catalog.entity.Facility;
import com.mumeom.backend.domain.catalog.mapper.FacilityMapper;
import com.mumeom.backend.domain.report.service.LlmCallException;
import com.mumeom.backend.domain.report.service.LlmReportClient;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * TourAPI 동기화로 채워진 시설 중 아직 웰니스 유형이 확정되지 않은 것을 LLM으로 분류한다.
 * facilities.wellness_type·is_type_confirmed는 큐레이션 컬럼이라 동기화 배치(TourApiSyncServiceImpl)는
 * 절대 건드리지 않는다 — 이 서비스가 그 컬럼을 다루는 유일한(그리고 명시적인) 경로다.
 * LlmReportClient를 재사용한다(리포트 서술 생성과 같은 provider 설정을 공유 — 프롬프트 형태만 다르다).
 */
@Slf4j
@Service
public class WellnessClassificationServiceImpl implements WellnessClassificationService {

    private static final Set<String> VALID_TYPES = Set.of("FOREST", "WATER", "INNER", "ACTIVITY");
    /** LLM 호출 실패·응답 파싱 실패 시에도 wellness_type은 반드시 채워야 한다 — 이때 쓰는 기본값. */
    private static final String DEFAULT_WELLNESS_TYPE = "ACTIVITY";
    private static final ObjectMapper MAPPER = new ObjectMapper();
    private static final Pattern CODE_FENCE = Pattern.compile("```(?:json)?|```");

    private static final String SYSTEM_PROMPT = """
            너는 국내 웰니스 관광 시설을 4가지 유형 중 하나로 분류하는 분류기다.
            유형: FOREST(숲·산림·자연휴양림 치유), WATER(온천·해양·물 치유), INNER(명상·사찰·힐링스테이·내면 치유), ACTIVITY(걷기·레저·체험 활동 치유).
            시설명과 개요만 보고 가장 가까운 유형 하나를 고른다. 확신이 낮으면 confidence를 낮게 준다.
            반드시 아래 JSON 형식으로만 답한다. 다른 텍스트를 붙이지 않는다.
            {"wellnessType": "FOREST" | "WATER" | "INNER" | "ACTIVITY", "confidence": 0.0~1.0 사이 숫자}
            """;

    private final FacilityMapper facilityMapper;
    private final ApiSyncLogMapper apiSyncLogMapper;
    private final LlmReportClient llmReportClient;

    public WellnessClassificationServiceImpl(FacilityMapper facilityMapper, ApiSyncLogMapper apiSyncLogMapper,
                                               LlmReportClient llmReportClient) {
        this.facilityMapper = facilityMapper;
        this.apiSyncLogMapper = apiSyncLogMapper;
        this.llmReportClient = llmReportClient;
    }

    @Override
    @Transactional
    public SyncResultResponse classifyUnconfirmed() {
        Instant startedAt = Instant.now();
        List<Facility> targets = facilityMapper.findAllActiveUnclassified();

        int total = 0;
        int confirmed = 0;
        int skipped = 0;
        int failed = 0;

        for (Facility facility : targets) {
            total++;
            String wellnessType;
            try {
                Classification result = classify(facility);
                // confidence가 낮아도 wellness_type은 반드시 채운다 — 미분류 상태로 남기지 않는다.
                wellnessType = (result != null) ? result.wellnessType() : DEFAULT_WELLNESS_TYPE;
            } catch (LlmCallException e) {
                failed++;
                wellnessType = DEFAULT_WELLNESS_TYPE;
                log.warn("웰니스 유형 분류 실패, 기본값({})으로 확정: facilityId={}",
                        DEFAULT_WELLNESS_TYPE, facility.getFacilityId(), e);
            }
            facilityMapper.confirmWellnessType(facility.getFacilityId(), wellnessType);
            confirmed++;
        }

        String status = failed == 0 ? "SUCCESS" : (total > failed ? "PARTIAL" : "FAILED");
        apiSyncLogMapper.insert(new ApiSyncLog(Ulid.generate(), "CLASSIFY_WELLNESS_TYPE", total, confirmed, 0,
                skipped, failed, status, null, startedAt, Instant.now()));
        return new SyncResultResponse("CLASSIFY_WELLNESS_TYPE", total, confirmed, 0, skipped);
    }

    private Classification classify(Facility facility) {
        String overview = facility.getOverview() != null
                ? facility.getOverview().substring(0, Math.min(400, facility.getOverview().length()))
                : "";
        String userPrompt = """
                시설명: %s
                주소: %s
                개요: %s
                """.formatted(facility.getFacilityName(), orEmpty(facility.getBaseAddr()), overview);

        LlmReportClient.LlmReportResult result = llmReportClient.generateNarrative(SYSTEM_PROMPT, userPrompt);
        return parse(result.rawText());
    }

    private Classification parse(String rawText) {
        if (rawText == null || rawText.isBlank()) return null;
        String cleaned = CODE_FENCE.matcher(rawText).replaceAll("").strip();
        try {
            JsonNode node = MAPPER.readTree(cleaned);
            String wellnessType = node.path("wellnessType").asText(null);
            double confidence = node.path("confidence").asDouble(0);
            if (wellnessType == null || !VALID_TYPES.contains(wellnessType)) return null;
            return new Classification(wellnessType, confidence);
        } catch (Exception e) {
            log.warn("웰니스 유형 분류 응답 파싱 실패: {}", rawText);
            return null;
        }
    }

    private static String orEmpty(String value) {
        return value != null ? value : "";
    }

    private record Classification(String wellnessType, double confidence) {
    }
}
