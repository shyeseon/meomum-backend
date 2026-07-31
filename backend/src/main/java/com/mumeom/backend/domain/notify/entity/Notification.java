package com.mumeom.backend.domain.notify.entity;

import lombok.Getter;

import java.time.Instant;

@Getter
public class Notification {

    private final String notificationId;
    private final String userId;
    private final String notiType;
    private final String title;
    private final String body;
    private final String referenceId;
    private final String idempotencyKey;
    private final String status;
    private final Instant scheduledAt;
    private final Instant readAt;
    private final Instant createdAt;

    public Notification(String notificationId, String userId, String notiType, String title, String body,
                         String referenceId, String idempotencyKey, String status, Instant scheduledAt,
                         Instant readAt, Instant createdAt) {
        this.notificationId = notificationId;
        this.userId = userId;
        this.notiType = notiType;
        this.title = title;
        this.body = body;
        this.referenceId = referenceId;
        this.idempotencyKey = idempotencyKey;
        this.status = status;
        this.scheduledAt = scheduledAt;
        this.readAt = readAt;
        this.createdAt = createdAt;
    }
}
