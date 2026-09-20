package com.mumeom.backend.domain.record.mapper;

import com.mumeom.backend.domain.record.entity.Setlog;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Optional;

@Mapper
public interface SetlogMapper {

    void insert(Setlog setlog);

    List<Setlog> findByUser(@Param("userId") String userId, @Param("limit") int limit);

    Optional<Setlog> findByIdForUser(@Param("setlogId") String setlogId, @Param("userId") String userId);

    void update(Setlog setlog);

    void insertEmotionTag(@Param("setlogId") String setlogId, @Param("tagCode") String tagCode);

    /** 해당 여행에서 작성자가 남긴 가장 최근 사진의 오브젝트 키. 피드 공유 카드에 인생네컷을 붙일 때 쓴다. */
    Optional<String> findLatestPhotoKeyByTrip(@Param("tripId") String tripId, @Param("userId") String userId);

    void deleteEmotionTags(@Param("setlogId") String setlogId);
}
