package com.mumeom.backend.domain.feed.service;

import com.mumeom.backend.domain.feed.entity.SharedRecord;

import java.util.List;

public interface FeedService {

    List<SharedRecord> getPublicFeed(String wellnessType, int page, int size);

    void shareTrip(String userId, String tripId, String reviewText);

    void unshare(String userId, String shareId);

    void report(String userId, String shareId, String reasonCode, String reasonText);
}
