package com.mumeom.backend.domain.catalog.entity;

import lombok.Getter;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * API 미러 + 큐레이션 이중 구조. 배치 동기화는 API 미러 필드만 갱신하고
 * wellnessType·isTypeConfirmed·isGovCertified·isCurated·tags(큐레이션 필드)는 절대 건드리지 않는다.
 */
@Getter
public class Facility {

    private final String facilityId;
    private final String contentId;
    private final String contentTypeId;
    private final String facilityName;
    private final String themaCd;
    private final String baseAddr;
    private final String detailAddr;
    private final String zipCd;
    private final String ldongRegnCd;
    private final String ldongSignguCd;
    private final BigDecimal mapX;
    private final BigDecimal mapY;
    private final String firstImage;
    private final String firstImage2;
    private final String tel;
    private final String overview;
    private final String useTime;
    private final String restDate;
    private final String parking;
    private final String expGuideRaw;
    private final Instant apiMdfcnAt;
    private final boolean isShown;
    private final Instant lastSeenAt;
    // 큐레이션 필드 — 배치 갱신 금지
    private final String wellnessType;
    private final boolean typeConfirmed;
    private final boolean govCertified;
    private final Integer certifiedYear;
    private final boolean curated;
    private final String tags;
    private final boolean active;
    private final Instant createdAt;
    private final Instant updatedAt;

    public Facility(String facilityId, String contentId, String contentTypeId, String facilityName,
                     String themaCd, String baseAddr, String detailAddr, String zipCd, String ldongRegnCd,
                     String ldongSignguCd, BigDecimal mapX, BigDecimal mapY, String firstImage, String firstImage2,
                     String tel, String overview, String useTime, String restDate, String parking,
                     String expGuideRaw, Instant apiMdfcnAt, boolean isShown, Instant lastSeenAt,
                     String wellnessType, boolean typeConfirmed, boolean govCertified, Integer certifiedYear,
                     boolean curated, String tags, boolean active, Instant createdAt, Instant updatedAt) {
        this.facilityId = facilityId;
        this.contentId = contentId;
        this.contentTypeId = contentTypeId;
        this.facilityName = facilityName;
        this.themaCd = themaCd;
        this.baseAddr = baseAddr;
        this.detailAddr = detailAddr;
        this.zipCd = zipCd;
        this.ldongRegnCd = ldongRegnCd;
        this.ldongSignguCd = ldongSignguCd;
        this.mapX = mapX;
        this.mapY = mapY;
        this.firstImage = firstImage;
        this.firstImage2 = firstImage2;
        this.tel = tel;
        this.overview = overview;
        this.useTime = useTime;
        this.restDate = restDate;
        this.parking = parking;
        this.expGuideRaw = expGuideRaw;
        this.apiMdfcnAt = apiMdfcnAt;
        this.isShown = isShown;
        this.lastSeenAt = lastSeenAt;
        this.wellnessType = wellnessType;
        this.typeConfirmed = typeConfirmed;
        this.govCertified = govCertified;
        this.certifiedYear = certifiedYear;
        this.curated = curated;
        this.tags = tags;
        this.active = active;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }
}
