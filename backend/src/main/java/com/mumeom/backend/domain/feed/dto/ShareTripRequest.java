package com.mumeom.backend.domain.feed.dto;

import jakarta.validation.constraints.Size;

public record ShareTripRequest(@Size(max = 500) String reviewText) {
}
