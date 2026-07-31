package com.mumeom.backend.domain.notify.mapper;

import com.mumeom.backend.domain.notify.entity.Notification;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface NotificationMapper {

    /** idempotency_key(tripId:notiType:scheduledDate) 충돌 시 무시 — 일정 변경 재생성 시 중복 발송 방지. */
    void insertIfAbsent(Notification notification);

    List<Notification> findUnread(@Param("userId") String userId, @Param("limit") int limit);

    void markRead(@Param("notificationId") String notificationId, @Param("userId") String userId);

    /** FOR UPDATE SKIP LOCKED로 멀티 인스턴스 스케줄러 중복 발송을 방지한다. */
    List<Notification> lockDueForDispatch(@Param("limit") int limit);

    void markSent(@Param("notificationId") String notificationId);

    void cancelByReference(@Param("referenceId") String referenceId);
}
