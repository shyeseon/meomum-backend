package com.mumeom.backend.domain.report.service;

import com.mumeom.backend.domain.report.domain.ComputedReport;

public interface ComputedReportService {

    /**
     * 코스/여행 전후 기록, 회복 경험 설문을 모아 리포트에 필요한 모든 수치를 서버에서 계산한다.
     * LLM은 이 결과 밖의 숫자를 만들어낼 수 없다.
     */
    ComputedReport build(String tripId, String userId);
}
