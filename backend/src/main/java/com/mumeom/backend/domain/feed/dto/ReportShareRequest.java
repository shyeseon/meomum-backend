package com.mumeom.backend.domain.feed.dto;

import jakarta.validation.constraints.NotBlank;

public record ReportShareRequest(@NotBlank String reasonCode, String reasonText) {
}
