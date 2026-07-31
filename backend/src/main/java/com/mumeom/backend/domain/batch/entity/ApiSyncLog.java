package com.mumeom.backend.domain.batch.entity;

import lombok.Getter;

import java.time.Instant;

@Getter
public class ApiSyncLog {

    private final String syncId;
    private final String syncKind;
    private final Integer totalCnt;
    private final Integer insertedCnt;
    private final Integer updatedCnt;
    private final Integer deactivatedCnt;
    private final Integer failedCnt;
    private final String status;
    private final String errorMsg;
    private final Instant startedAt;
    private final Instant endedAt;

    public ApiSyncLog(String syncId, String syncKind, Integer totalCnt, Integer insertedCnt, Integer updatedCnt,
                       Integer deactivatedCnt, Integer failedCnt, String status, String errorMsg,
                       Instant startedAt, Instant endedAt) {
        this.syncId = syncId;
        this.syncKind = syncKind;
        this.totalCnt = totalCnt;
        this.insertedCnt = insertedCnt;
        this.updatedCnt = updatedCnt;
        this.deactivatedCnt = deactivatedCnt;
        this.failedCnt = failedCnt;
        this.status = status;
        this.errorMsg = errorMsg;
        this.startedAt = startedAt;
        this.endedAt = endedAt;
    }
}
