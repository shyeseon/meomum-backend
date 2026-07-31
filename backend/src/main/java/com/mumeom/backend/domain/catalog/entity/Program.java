package com.mumeom.backend.domain.catalog.entity;

import lombok.Getter;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * source_key(sha256(facility_id + normalized_name)) 기준 안정 키.
 * 재파싱 시 DELETE 후 재삽입 금지 — program_id가 바뀌면 북마크·일정 참조가 끊어진다.
 */
@Getter
public class Program {

    private final String programId;
    private final String facilityId;
    private final String sourceKey;
    private final String programName;
    private final String normalizedName;
    private final String wellnessType;
    private final String displayCategory;
    private final String durationType;
    private final Integer durationMin;
    private final boolean needsReservation;
    private final String description;
    private final String thumbnailUrl;
    private final String priceText;
    private final String difficulty;
    private final String sourceKind;
    private final BigDecimal parseConfidence;
    private final boolean active;
    private final Instant createdAt;

    public Program(String programId, String facilityId, String sourceKey, String programName,
                    String normalizedName, String wellnessType, String displayCategory, String durationType,
                    Integer durationMin, boolean needsReservation, String description, String thumbnailUrl,
                    String priceText, String difficulty, String sourceKind, BigDecimal parseConfidence,
                    boolean active, Instant createdAt) {
        this.programId = programId;
        this.facilityId = facilityId;
        this.sourceKey = sourceKey;
        this.programName = programName;
        this.normalizedName = normalizedName;
        this.wellnessType = wellnessType;
        this.displayCategory = displayCategory;
        this.durationType = durationType;
        this.durationMin = durationMin;
        this.needsReservation = needsReservation;
        this.description = description;
        this.thumbnailUrl = thumbnailUrl;
        this.priceText = priceText;
        this.difficulty = difficulty;
        this.sourceKind = sourceKind;
        this.parseConfidence = parseConfidence;
        this.active = active;
        this.createdAt = createdAt;
    }

    /** VERIFIED·MANUAL만 코스 담기에 노출된다 (PARSED는 상세 화면 텍스트로만 표시). */
    public boolean isSelectableForItinerary() {
        return active && ("VERIFIED".equals(sourceKind) || "MANUAL".equals(sourceKind));
    }
}
