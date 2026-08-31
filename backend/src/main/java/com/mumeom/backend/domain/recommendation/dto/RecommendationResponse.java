package com.mumeom.backend.domain.recommendation.dto;

public record RecommendationResponse(
        String facilityId,
        String facilityName,
        String wellnessType,
        String baseAddr,
        String firstImage,
        boolean govCertified,
        int matchPercent,
        String programId,
        String programName,
        String durationType,
        Integer durationMin,
        String priceText
) {
}
