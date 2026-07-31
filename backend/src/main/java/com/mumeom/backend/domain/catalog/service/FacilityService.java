package com.mumeom.backend.domain.catalog.service;

import com.mumeom.backend.domain.catalog.entity.Facility;

import java.util.List;

public interface FacilityService {

    Facility getById(String facilityId);

    List<Facility> search(String wellnessType, String ldongRegnCd, int page, int size);
}
