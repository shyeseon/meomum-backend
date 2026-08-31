package com.mumeom.backend.domain.report.domain;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * LLM 원시 응답을 {@link ReportNarrative}로 파싱하고, 서버가 제공하지 않은 숫자가 등장했는지 검증한다
 * (BACKEND.md 3.6절 안전장치 — "LLM 응답에 없는 숫자 등장 → 폴백").
 */
public final class ReportJsonValidator {

    private static final ObjectMapper MAPPER = new ObjectMapper();
    private static final Pattern CODE_FENCE = Pattern.compile("```(?:json)?|```");
    private static final Pattern NUMBER = Pattern.compile("\\d+");

    private ReportJsonValidator() {
    }

    public static ReportNarrative parse(String rawText) {
        if (rawText == null || rawText.isBlank()) {
            throw new ReportParseException("LLM 응답이 비어 있음");
        }
        String cleaned = CODE_FENCE.matcher(rawText).replaceAll("").strip();
        try {
            JsonNode node = MAPPER.readTree(cleaned);
            return new ReportNarrative(
                    textOrNull(node, "headline"),
                    textOrNull(node, "bestMoment"),
                    textOrNull(node, "typeInsight"),
                    textOrNull(node, "healingSummary"),
                    textOrNull(node, "nextSuggestion"));
        } catch (Exception e) {
            throw new ReportParseException("LLM 응답을 JSON으로 파싱하지 못함", e);
        }
    }

    private static String textOrNull(JsonNode node, String field) {
        JsonNode value = node.get(field);
        return (value == null || value.isNull()) ? null : value.asText();
    }

    /**
     * 두 자리 이상 숫자만 검사한다. 한 자리 숫자(0~9)는 "3일차", "네 가지" 같은 자연스러운 개수 표현에서
     * 흔히 등장해 오탐이 크므로 제외한다 — 실제 0~100점 축 점수·변화량이 조작됐는지가 방어 대상이다.
     */
    public static boolean hasFabricatedNumber(ReportNarrative narrative, Set<String> allowedNumbers) {
        return containsFabricated(narrative.headline(), allowedNumbers)
                || containsFabricated(narrative.bestMoment(), allowedNumbers)
                || containsFabricated(narrative.typeInsight(), allowedNumbers)
                || containsFabricated(narrative.healingSummary(), allowedNumbers)
                || containsFabricated(narrative.nextSuggestion(), allowedNumbers);
    }

    private static boolean containsFabricated(String text, Set<String> allowedNumbers) {
        if (text == null) {
            return false;
        }
        Matcher matcher = NUMBER.matcher(text);
        while (matcher.find()) {
            String token = matcher.group();
            if (token.length() >= 2 && !allowedNumbers.contains(token)) {
                return true;
            }
        }
        return false;
    }
}
