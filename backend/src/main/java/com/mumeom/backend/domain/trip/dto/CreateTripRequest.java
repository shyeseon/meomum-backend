package com.mumeom.backend.domain.trip.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;

public record CreateTripRequest(@NotBlank String tripTitle, String regionName,
                                 @NotNull LocalDate startDate, @NotNull LocalDate endDate) {
}
