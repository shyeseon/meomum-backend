package com.mumeom.backend.domain.batch.service;

import java.math.BigDecimal;
import java.util.List;

public interface ProgramParsingService {

    /** facility.expGuideRaw(체험 안내 자유 텍스트)를 파싱해 프로그램 후보 목록을 만든다. */
    List<ParsedCandidate> parse(String expGuideRaw);

    /** 재파싱 시 program_id를 유지하기 위한 안정 키. sha256(facilityId + "|" + normalizedName). */
    String buildSourceKey(String facilityId, String normalizedName);

    /** rest_date와 overview를 모두 스캔해 예약 필수 여부를 판별한다. "100% 사전예약제" 문구가 overview에만 있는 사례가 있다. */
    boolean needsReservation(String restDate, String overview);

    record ParsedCandidate(String programName, String normalizedName, BigDecimal confidence) {
    }
}
