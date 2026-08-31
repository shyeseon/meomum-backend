package com.mumeom.backend.domain.report.service.impl;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.mumeom.backend.domain.report.service.LlmCallException;
import com.mumeom.backend.domain.report.service.LlmReportClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.List;
import java.util.Map;

/**
 * Cloudflare Workers AI(OpenAI 호환 chat/completions) 연동. 사진·개인정보는 전송하지 않는다 —
 * 프롬프트는 computed_json에서 뽑은 익명 수치와 여행 제목·지역명뿐이다.
 * 1차 모델(mumeom.llm.model) 호출이 실패하면 폴백 모델(mumeom.llm.fallback-model)로 1회만 더 시도한다.
 * mumeom.llm.provider=cloudflare일 때 활성화된다.
 */
@Component
@ConditionalOnProperty(prefix = "mumeom.llm", name = "provider", havingValue = "cloudflare")
public class CloudflareReportClient implements LlmReportClient {

    private static final Logger log = LoggerFactory.getLogger(CloudflareReportClient.class);
    private static final ObjectMapper MAPPER = new ObjectMapper();
    private static final int MAX_TOKENS = 1024;

    private final RestClient restClient;
    private final String apiToken;
    private final String model;
    private final String fallbackModel;

    public CloudflareReportClient(@Value("${mumeom.llm.cloudflare.api-token:}") String apiToken,
                                   @Value("${mumeom.llm.cloudflare.account-id:}") String accountId,
                                   @Value("${mumeom.llm.model:@cf/openai/gpt-oss-120b}") String model,
                                   @Value("${mumeom.llm.fallback-model:}") String fallbackModel,
                                   @Value("${mumeom.llm.connect-timeout-ms:5000}") int connectTimeoutMs,
                                   @Value("${mumeom.llm.read-timeout-ms:30000}") int readTimeoutMs) {
        this.apiToken = apiToken;
        this.model = model;
        this.fallbackModel = (fallbackModel == null || fallbackModel.isBlank()) ? null : fallbackModel;

        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(connectTimeoutMs);
        requestFactory.setReadTimeout(readTimeoutMs);

        String baseUrl = "https://api.cloudflare.com/client/v4/accounts/" + accountId + "/ai/v1/chat/completions";
        this.restClient = RestClient.builder()
                .baseUrl(baseUrl)
                .requestFactory(requestFactory)
                .build();
    }

    @Override
    public LlmReportResult generateNarrative(String systemPrompt, String userPrompt) {
        if (apiToken == null || apiToken.isBlank()) {
            throw new LlmCallException("CLOUDFLARE_API_TOKEN이 설정되지 않음");
        }

        try {
            return call(model, systemPrompt, userPrompt);
        } catch (LlmCallException primaryFailure) {
            if (fallbackModel == null) {
                throw primaryFailure;
            }
            log.warn("cloudflare primary model({}) 호출 실패, fallback({})로 재시도", model, fallbackModel, primaryFailure);
            return call(fallbackModel, systemPrompt, userPrompt);
        }
    }

    private LlmReportResult call(String targetModel, String systemPrompt, String userPrompt) {
        Map<String, Object> body = Map.of(
                "model", targetModel,
                "max_tokens", MAX_TOKENS,
                "messages", List.of(
                        Map.of("role", "system", "content", systemPrompt),
                        Map.of("role", "user", "content", userPrompt)));

        String responseBody;
        try {
            responseBody = restClient.post()
                    .uri("")
                    .contentType(MediaType.APPLICATION_JSON)
                    .header("Authorization", "Bearer " + apiToken)
                    .body(body)
                    .retrieve()
                    .body(String.class);
        } catch (RestClientException e) {
            throw new LlmCallException("LLM 호출 실패 (model=" + targetModel + ")", e);
        }

        if (responseBody == null || responseBody.isBlank()) {
            throw new LlmCallException("LLM 응답이 비어 있음 (model=" + targetModel + ")");
        }

        try {
            JsonNode root = MAPPER.readTree(responseBody);
            JsonNode choices = root.path("choices");
            if (!choices.isArray() || choices.isEmpty()) {
                throw new LlmCallException("LLM 응답에 choices가 없음 (model=" + targetModel + ")");
            }
            String text = choices.get(0).path("message").path("content").asText(null);
            if (text == null || text.isBlank()) {
                throw new LlmCallException("LLM 응답 content가 비어 있음 (model=" + targetModel + ")");
            }
            return new LlmReportResult(text, targetModel);
        } catch (LlmCallException e) {
            throw e;
        } catch (Exception e) {
            throw new LlmCallException("LLM 응답 파싱 실패 (model=" + targetModel + ")", e);
        }
    }
}
