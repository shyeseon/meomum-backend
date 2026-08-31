package com.mumeom.backend.domain.recommendation.service;

import com.mumeom.backend.domain.recommendation.dto.RecommendationResponse;

import java.util.List;

public interface RecommendationService {

    /**
     * 사용자의 현재 웰니스 유형 검사 결과(4유형 점수)를 바탕으로 시설을 정렬해 추천한다.
     * 규칙 기반 매칭이며 LLM은 사용하지 않는다. 승자 유형만으로 필터링하지 않고 4유형 전체 점수 비중으로
     * 랭킹하므로, 승자 유형이 같아도 부유형 점수가 다른 두 사용자는 서로 다른 추천을 받는다.
     */
    List<RecommendationResponse> recommend(String userId, int size);
}
