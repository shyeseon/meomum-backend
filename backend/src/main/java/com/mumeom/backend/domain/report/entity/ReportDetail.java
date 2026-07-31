package com.mumeom.backend.domain.report.entity;

import lombok.Getter;

@Getter
public class ReportDetail {

    private final String detailId;
    private final String reportId;
    private final String itineraryItemId;
    private final int displayOrder;
    private final Short bodyRelaxationBefore;
    private final Short bodyRelaxationAfter;
    private final Short mentalCalmBefore;
    private final Short mentalCalmAfter;
    private final Short vitalityBefore;
    private final Short vitalityAfter;
    private final Short recoverySenseBefore;
    private final Short recoverySenseAfter;
    private final String comparisonStatus;
    private final String summaryText;

    public ReportDetail(String detailId, String reportId, String itineraryItemId, int displayOrder,
                         Short bodyRelaxationBefore, Short bodyRelaxationAfter, Short mentalCalmBefore,
                         Short mentalCalmAfter, Short vitalityBefore, Short vitalityAfter,
                         Short recoverySenseBefore, Short recoverySenseAfter, String comparisonStatus,
                         String summaryText) {
        this.detailId = detailId;
        this.reportId = reportId;
        this.itineraryItemId = itineraryItemId;
        this.displayOrder = displayOrder;
        this.bodyRelaxationBefore = bodyRelaxationBefore;
        this.bodyRelaxationAfter = bodyRelaxationAfter;
        this.mentalCalmBefore = mentalCalmBefore;
        this.mentalCalmAfter = mentalCalmAfter;
        this.vitalityBefore = vitalityBefore;
        this.vitalityAfter = vitalityAfter;
        this.recoverySenseBefore = recoverySenseBefore;
        this.recoverySenseAfter = recoverySenseAfter;
        this.comparisonStatus = comparisonStatus;
        this.summaryText = summaryText;
    }
}
