package com.mumeom.backend.domain.catalog.dto;

import com.mumeom.backend.domain.catalog.entity.Facility;

public record FacilityResponse(
        String facilityId,
        String facilityName,
        String wellnessType,
        String baseAddr,
        String firstImage,
        boolean govCertified
) {
    public static FacilityResponse from(Facility facility) {
        return new FacilityResponse(
                facility.getFacilityId(), facility.getFacilityName(), facility.getWellnessType(),
                facility.getBaseAddr(), facility.getFirstImage(), facility.isGovCertified());
    }
}
