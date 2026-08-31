package com.mumeom.backend.domain.report.service;

/** LLM 호출의 지연·타임아웃·사용량 제한 등 정상 범주의 실패. 워커가 재시도 대상으로 취급한다. */
public class LlmCallException extends RuntimeException {

    public LlmCallException(String message, Throwable cause) {
        super(message, cause);
    }

    public LlmCallException(String message) {
        super(message);
    }
}
