package com.mumeom.backend.domain.feed.service;

import com.mumeom.backend.domain.feed.entity.SharedRecord;
import com.mumeom.backend.domain.feed.entity.SharedRecordWithStops;

import java.util.List;
import java.util.Optional;

public interface FeedService {

    /** 각 항목에 그 여행의 방문지 목록(stops)이 같이 붙어 나온다. */
    List<SharedRecordWithStops> getPublicFeed(String wellnessType, int page, int size);

    /** 최근 7일 내 공개 공유 중 4축 변화량이 가장 큰 1건. 없으면 empty. */
    Optional<SharedRecordWithStops> getWeeklyBest();

    /** 이 여행을 내가 이미 공유했는지 — "공유하기 ↔ 공유 취소" 토글용. */
    Optional<SharedRecord> getMyShareForTrip(String userId, String tripId);

    /** 새로 만든 shareId를 반환한다. */
    String shareTrip(String userId, String tripId, String reviewText);

    void unshare(String userId, String shareId);

    void report(String userId, String shareId, String reasonCode, String reasonText);
}
