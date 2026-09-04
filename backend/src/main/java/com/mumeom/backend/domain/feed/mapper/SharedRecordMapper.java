package com.mumeom.backend.domain.feed.mapper;

import com.mumeom.backend.domain.feed.entity.SharedRecord;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Optional;

@Mapper
public interface SharedRecordMapper {

    void insert(SharedRecord record);

    /** 동의 유효성(uc.consent_type='SHARE' AND is_agreed AND withdrawn_at IS NULL)을 함께 확인한다. */
    List<SharedRecord> findPublicFeed(@Param("wellnessType") String wellnessType,
                                       @Param("limit") int limit, @Param("offset") int offset);

    /** 최근 7일 내 공개(PUBLIC·PASSED) 공유 중 4축 변화량 중 최댓값이 가장 큰 1건. */
    Optional<SharedRecord> findWeeklyBest();

    /** 이 사용자가 이 여행을 이미(현재 PUBLIC 상태로) 공유했는지 — "공유하기 ↔ 공유 취소" 토글용. */
    Optional<SharedRecord> findMyShareForTrip(@Param("userId") String userId, @Param("tripId") String tripId);

    /** shareId가 실제로 이 userId 소유일 때만 상태를 바꾼다. 영향받은 행 수(0이면 소유 아님/존재 안 함)를 반환한다. */
    int updateStatusForOwner(@Param("shareId") String shareId, @Param("userId") String userId,
                              @Param("status") String status);

    /** SHARE 동의 철회 시 일괄 전환. 재동의해도 자동 복구하지 않는다. */
    void hideAllByConsentWithdrawn(@Param("userId") String userId);
}
