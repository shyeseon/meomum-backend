package com.mumeom.backend.domain.trip.dto;

import com.mumeom.backend.domain.trip.entity.Trip;

import java.time.LocalDate;

public record TripResponse(
        String tripId,
        String tripTitle,
        String regionName,
        LocalDate startDate,
        LocalDate endDate,
        String status,
        String createdFrom
) {
    public static TripResponse from(Trip trip) {
        return new TripResponse(trip.getTripId(), trip.getTripTitle(), trip.getRegionName(),
                trip.getStartDate(), trip.getEndDate(), trip.getStatus(), trip.getCreatedFrom());
    }
}
