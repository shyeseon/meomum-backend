package com.mumeom.backend.domain.trip.entity;

import lombok.Getter;

import java.time.Instant;
import java.time.LocalDate;

@Getter
public class Trip {

    private final String tripId;
    private final String userId;
    private final String tripTitle;
    private final String templateId;
    private final String regionName;
    private final String coverPhotoLocalKey;
    private final String mainEmotion;
    private final LocalDate startDate;
    private final LocalDate endDate;
    private final String status;
    private final String typeAtTrip;
    private final String createdFrom;
    private final Instant createdAt;
    private final Instant updatedAt;

    public Trip(String tripId, String userId, String tripTitle, String templateId, String regionName,
                String coverPhotoLocalKey, String mainEmotion, LocalDate startDate, LocalDate endDate,
                String status, String typeAtTrip, String createdFrom, Instant createdAt, Instant updatedAt) {
        this.tripId = tripId;
        this.userId = userId;
        this.tripTitle = tripTitle;
        this.templateId = templateId;
        this.regionName = regionName;
        this.coverPhotoLocalKey = coverPhotoLocalKey;
        this.mainEmotion = mainEmotion;
        this.startDate = startDate;
        this.endDate = endDate;
        this.status = status;
        this.typeAtTrip = typeAtTrip;
        this.createdFrom = createdFrom;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public static Trip draft(String tripId, String userId, String tripTitle, String templateId,
                              String regionName, String typeAtTrip, String createdFrom) {
        return draft(tripId, userId, tripTitle, templateId, regionName, typeAtTrip, createdFrom, null, null);
    }

    public static Trip draft(String tripId, String userId, String tripTitle, String templateId,
                              String regionName, String typeAtTrip, String createdFrom,
                              LocalDate startDate, LocalDate endDate) {
        return new Trip(tripId, userId, tripTitle, templateId, regionName, null, null,
                startDate, endDate, "DRAFT", typeAtTrip, createdFrom, Instant.now(), null);
    }
}
