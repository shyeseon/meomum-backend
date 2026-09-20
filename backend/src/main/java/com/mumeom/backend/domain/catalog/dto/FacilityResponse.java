package com.mumeom.backend.domain.catalog.dto;

import com.mumeom.backend.domain.catalog.entity.Facility;

public record FacilityResponse(
        String facilityId,
        String facilityName,
        String wellnessType,
        String baseAddr,
        String firstImage,
        boolean govCertified,
        String overview,
        String tel,
        String useTime,
        String restDate,
        String parking
) {
    public static FacilityResponse from(Facility facility) {
        return new FacilityResponse(
                facility.getFacilityId(), facility.getFacilityName(), facility.getWellnessType(),
                facility.getBaseAddr(), facility.getFirstImage(), facility.isGovCertified(),
                facility.getOverview(), facility.getTel(), facility.getUseTime(),
                facility.getRestDate(), facility.getParking());
    }
}
