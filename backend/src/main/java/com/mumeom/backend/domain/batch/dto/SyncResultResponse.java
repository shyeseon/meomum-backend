package com.mumeom.backend.domain.batch.dto;

public record SyncResultResponse(String syncKind, int totalCount, int insertedCount, int updatedCount, int deactivatedCount) {
}
