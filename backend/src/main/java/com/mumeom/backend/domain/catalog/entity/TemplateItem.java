package com.mumeom.backend.domain.catalog.entity;

import lombok.Getter;

import java.time.LocalTime;

@Getter
public class TemplateItem {

    private final String itemId;
    private final String templateId;
    private final String itemType;
    private final int dayNo;
    private final LocalTime startTime;
    private final String itemName;
    private final String programId;
    private final int displayOrder;

    public TemplateItem(String itemId, String templateId, String itemType, int dayNo, LocalTime startTime,
                         String itemName, String programId, int displayOrder) {
        this.itemId = itemId;
        this.templateId = templateId;
        this.itemType = itemType;
        this.dayNo = dayNo;
        this.startTime = startTime;
        this.itemName = itemName;
        this.programId = programId;
        this.displayOrder = displayOrder;
    }
}
