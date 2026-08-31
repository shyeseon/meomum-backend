package com.mumeom.backend.domain.report.domain;

/** LLM 응답을 report_json 스키마로 파싱하지 못했을 때. 워커는 이를 호출 실패와 동일하게 재시도 대상으로 취급한다. */
public class ReportParseException extends RuntimeException {

    public ReportParseException(String message, Throwable cause) {
        super(message, cause);
    }

    public ReportParseException(String message) {
        super(message);
    }
}
