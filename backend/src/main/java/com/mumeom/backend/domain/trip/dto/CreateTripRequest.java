package com.mumeom.backend.domain.trip.dto;

import jakarta.validation.constraints.NotBlank;

public record CreateTripRequest(@NotBlank String tripTitle, String regionName) {
}
