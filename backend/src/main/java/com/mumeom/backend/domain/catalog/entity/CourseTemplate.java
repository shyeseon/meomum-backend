package com.mumeom.backend.domain.catalog.entity;

import lombok.Getter;

@Getter
public class CourseTemplate {

    private final String templateId;
    private final String title;
    private final String wellnessType;
    private final String regionName;
    private final int durationNights;
    private final String coverImageUrl;
    private final String description;
    private final boolean active;

    public CourseTemplate(String templateId, String title, String wellnessType, String regionName,
                           int durationNights, String coverImageUrl, String description, boolean active) {
        this.templateId = templateId;
        this.title = title;
        this.wellnessType = wellnessType;
        this.regionName = regionName;
        this.durationNights = durationNights;
        this.coverImageUrl = coverImageUrl;
        this.description = description;
        this.active = active;
    }
}
