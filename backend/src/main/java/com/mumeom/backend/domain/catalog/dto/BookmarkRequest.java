package com.mumeom.backend.domain.catalog.dto;

import jakarta.validation.constraints.NotBlank;

public record BookmarkRequest(@NotBlank String targetType, @NotBlank String targetId) {
}
