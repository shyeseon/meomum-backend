package com.mumeom.backend.domain.notify.dto;

import com.mumeom.backend.domain.notify.entity.Notification;

public record NotificationResponse(String notificationId, String notiType, String title, String body) {
    public static NotificationResponse from(Notification entity) {
        return new NotificationResponse(entity.getNotificationId(), entity.getNotiType(),
                entity.getTitle(), entity.getBody());
    }
}
