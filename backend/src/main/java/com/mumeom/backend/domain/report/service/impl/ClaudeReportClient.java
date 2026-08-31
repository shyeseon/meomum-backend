package com.mumeom.backend.domain.report.service.impl;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.mumeom.backend.domain.report.service.LlmCallException;
import com.mumeom.backend.domain.report.service.LlmReportClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Anthropic Messages API(Claude) 연동. 사진·개인정보는 이 클라이언트를 통해 전송하지 않는다 —
 * 프롬프트는 computed_json에서 뽑은 익명 수치와 여행 제목·지역명뿐이다.
 * mumeom.llm.provider=claude(기본값)일 때만 활성화된다. {@link CloudflareReportClient} 참고.
 */
@Component
@ConditionalOnProperty(prefix = "mumeom.llm", name = "provider", havingValue = "claude", matchIfMissing = true)
public class ClaudeReportClient implements LlmReportClient {

    private static final ObjectMapper MAPPER = new ObjectMapper();
    private static final String ANTHROPIC_VERSION = "2023-06-01";
    private static final int MAX_TOKENS = 1024;

    private final RestClient restClient;
    private final String apiKey;
    private final String model;

    public ClaudeReportClient(@Value("${mumeom.llm.api-key:}") String apiKey,
                               @Value("${mumeom.llm.model:claude-sonnet-5}") String model,
                               @Value("${mumeom.llm.base-url:https://api.anthropic.com/v1/messages}") String baseUrl,
                               @Value("${mumeom.llm.connect-timeout-ms:5000}") int connectTimeoutMs,
                               @Value("${mumeom.llm.read-timeout-ms:30000}") int readTimeoutMs) {
        this.apiKey = apiKey;
        this.model = model;

        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(connectTimeoutMs);
        requestFactory.setReadTimeout(readTimeoutMs);

        this.restClient = RestClient.builder()
                .baseUrl(baseUrl)
                .requestFactory(requestFactory)
                .build();
    }

    @Override
    public LlmReportResult generateNarrative(String systemPrompt, String userPrompt) {
        if (apiKey == null || apiKey.isBlank()) {
            throw new LlmCallException("LLM_API_KEY가 설정되지 않음");
        }

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("model", model);
        body.put("max_tokens", MAX_TOKENS);
        body.put("system", systemPrompt);
        body.put("messages", List.of(Map.of("role", "user", "content", userPrompt)));

        String responseBody;
        try {
            responseBody = restClient.post()
                    .uri("")
                    .contentType(MediaType.APPLICATION_JSON)
                    .header("x-api-key", apiKey)
                    .header("anthropic-version", ANTHROPIC_VERSION)
                    .body(body)
                    .retrieve()
                    .body(String.class);
        } catch (RestClientException e) {
            throw new LlmCallException("LLM 호출 실패", e);
        }

        if (responseBody == null || responseBody.isBlank()) {
            throw new LlmCallException("LLM 응답이 비어 있음");
        }

        try {
            JsonNode root = MAPPER.readTree(responseBody);
            JsonNode content = root.path("content");
            if (!content.isArray() || content.isEmpty()) {
                throw new LlmCallException("LLM 응답에 content가 없음");
            }
            String text = content.get(0).path("text").asText(null);
            if (text == null || text.isBlank()) {
                throw new LlmCallException("LLM 응답 text가 비어 있음");
            }
            return new LlmReportResult(text, model);
        } catch (LlmCallException e) {
            throw e;
        } catch (Exception e) {
            throw new LlmCallException("LLM 응답 파싱 실패", e);
        }
    }
}
