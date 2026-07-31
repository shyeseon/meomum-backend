package com.mumeom.backend.domain.notify.service;

import com.mumeom.backend.domain.notify.entity.Notification;

import java.util.List;

public interface NotificationService {

    List<Notification> getUnread(String userId, int limit);

    void markRead(String userId, String notificationId);
}
