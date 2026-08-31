package com.mumeom.backend.domain.report.service;

public interface LlmReportClient {

    /**
     * 시스템/유저 프롬프트로 LLM을 호출해 원시 텍스트(JSON이어야 함)를 받는다.
     * 네트워크 오류·타임아웃·빈 응답은 {@link LlmCallException}으로 통일해 던진다.
     */
    LlmReportResult generateNarrative(String systemPrompt, String userPrompt);

    record LlmReportResult(String rawText, String modelName) {
    }
}
