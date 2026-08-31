package com.mumeom.backend.domain.feed.service;

import com.mumeom.backend.domain.feed.entity.SharedRecord;

import java.util.List;
import java.util.Optional;

public interface FeedService {

    List<SharedRecord> getPublicFeed(String wellnessType, int page, int size);

    /** 최근 7일 내 공개 공유 중 4축 변화량이 가장 큰 1건. 없으면 empty. */
    Optional<SharedRecord> getWeeklyBest();

    void shareTrip(String userId, String tripId, String reviewText);

    void unshare(String userId, String shareId);

    void report(String userId, String shareId, String reasonCode, String reasonText);
}
