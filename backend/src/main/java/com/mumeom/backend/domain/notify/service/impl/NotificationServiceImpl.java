package com.mumeom.backend.domain.notify.service.impl;

import com.mumeom.backend.domain.notify.entity.Notification;
import com.mumeom.backend.domain.notify.mapper.NotificationMapper;
import com.mumeom.backend.domain.notify.service.NotificationService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class NotificationServiceImpl implements NotificationService {

    private final NotificationMapper notificationMapper;

    public NotificationServiceImpl(NotificationMapper notificationMapper) {
        this.notificationMapper = notificationMapper;
    }

    @Override
    public List<Notification> getUnread(String userId, int limit) {
        return notificationMapper.findUnread(userId, limit);
    }

    @Override
    @Transactional
    public void markRead(String userId, String notificationId) {
        notificationMapper.markRead(notificationId, userId);
    }
}
