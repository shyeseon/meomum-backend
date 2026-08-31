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

    void deleteEmotionTags(@Param("setlogId") String setlogId);
}
