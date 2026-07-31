package com.mumeom.backend.domain.batch.entity;

import lombok.Getter;

import java.time.Instant;

/** users에 CASCADE가 없으므로 단계별로 명시 삭제한다: DB_PURGED -> STORAGE_PURGED -> CACHE_PURGED -> COMPLETED. */
@Getter
public class AccountDeletionJob {

    private final String deletionJobId;
    private final String userId;
    private final String emailHash;
    private final String status;
    private final Instant scheduledAt;

    public AccountDeletionJob(String deletionJobId, String userId, String emailHash, String status,
                               Instant scheduledAt) {
        this.deletionJobId = deletionJobId;
        this.userId = userId;
        this.emailHash = emailHash;
        this.status = status;
        this.scheduledAt = scheduledAt;
    }
}
