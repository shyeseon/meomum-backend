package com.mumeom.backend.domain.record.entity;

import lombok.Getter;

import java.time.Instant;

/** 사진 원본은 저장하지 않는다. 다른 기기 접근 시 안내 문구를 표시하기 위한 등록부. */
@Getter
public class RecordLocalAsset {

    private final String localAssetId;
    private final String userId;
    private final String deviceId;
    private final String domainType;
    private final String domainId;
    private final String assetType;
    private final String localKey;
    private final String status;
    private final Instant registeredAt;

    public RecordLocalAsset(String localAssetId, String userId, String deviceId, String domainType,
                             String domainId, String assetType, String localKey, String status,
                             Instant registeredAt) {
        this.localAssetId = localAssetId;
        this.userId = userId;
        this.deviceId = deviceId;
        this.domainType = domainType;
        this.domainId = domainId;
        this.assetType = assetType;
        this.localKey = localKey;
        this.status = status;
        this.registeredAt = registeredAt;
    }
}
