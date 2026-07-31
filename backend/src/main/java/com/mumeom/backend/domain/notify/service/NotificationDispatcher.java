package com.mumeom.backend.domain.notify.service;

import com.mumeom.backend.domain.notify.entity.Notification;
import com.mumeom.backend.domain.notify.mapper.NotificationMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * 멀티 인스턴스 대응이 필수 — 여러 서버에서 스케줄러가 돌면 같은 알림이 중복 발송된다.
 * FOR UPDATE SKIP LOCKED로 행 단위 경합은 막는다. 인스턴스 수가 늘어나면 ShedLock으로
 * 스케줄 자체의 중복 실행도 막는 것을 검토한다(TODO).
 */
@Component
public class NotificationDispatcher {

    private static final Logger log = LoggerFactory.getLogger(NotificationDispatcher.class);

    private final NotificationMapper notificationMapper;

    public NotificationDispatcher(NotificationMapper notificationMapper) {
        this.notificationMapper = notificationMapper;
    }

    @Scheduled(fixedDelayString = "PT30S")
    @Transactional
    public void dispatchDue() {
        List<Notification> due = notificationMapper.lockDueForDispatch(100);
        for (Notification notification : due) {
            // TODO: 실제 푸시 게이트웨이(FCM 등) 연동. user_id(ULID) 외 개인정보는 로그에 남기지 않는다.
            log.info("notification dispatch stub notificationId={} type={}",
                    notification.getNotificationId(), notification.getNotiType());
            notificationMapper.markSent(notification.getNotificationId());
        }
    }
}
