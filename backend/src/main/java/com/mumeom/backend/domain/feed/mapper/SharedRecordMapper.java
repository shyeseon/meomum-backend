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

    void updateStatus(@Param("shareId") String shareId, @Param("status") String status);

    /** SHARE 동의 철회 시 일괄 전환. 재동의해도 자동 복구하지 않는다. */
    void hideAllByConsentWithdrawn(@Param("userId") String userId);
}
