package com.mumeom.backend.domain.record.entity;

import lombok.Getter;

import java.time.Instant;
import java.time.LocalDate;

@Getter
public class Setlog {

    private final String setlogId;
    private final String userId;
    private final String tripId;
    private final String itineraryItemId;
    private final LocalDate logDate;
    private final String title;
    private final String locationName;
    private final String mainEmotion;
    private final Short scoreBodyRelaxation;
    private final Short scoreMentalCalm;
    private final Short scoreVitality;
    private final Short scoreRecoverySense;
    private final String photoLocalKey;
    private final String memo;
    private final Instant createdAt;

    public Setlog(String setlogId, String userId, String tripId, String itineraryItemId, LocalDate logDate,
                   String title, String locationName, String mainEmotion, Short scoreBodyRelaxation,
                   Short scoreMentalCalm, Short scoreVitality, Short scoreRecoverySense, String photoLocalKey,
                   String memo, Instant createdAt) {
        this.setlogId = setlogId;
        this.userId = userId;
        this.tripId = tripId;
        this.itineraryItemId = itineraryItemId;
        this.logDate = logDate;
        this.title = title;
        this.locationName = locationName;
        this.mainEmotion = mainEmotion;
        this.scoreBodyRelaxation = scoreBodyRelaxation;
        this.scoreMentalCalm = scoreMentalCalm;
        this.scoreVitality = scoreVitality;
        this.scoreRecoverySense = scoreRecoverySense;
        this.photoLocalKey = photoLocalKey;
        this.memo = memo;
        this.createdAt = createdAt;
    }
}
