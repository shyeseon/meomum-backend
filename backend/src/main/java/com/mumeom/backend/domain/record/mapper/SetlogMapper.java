package com.mumeom.backend.domain.record.mapper;

import com.mumeom.backend.domain.record.entity.Setlog;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface SetlogMapper {

    void insert(Setlog setlog);

    List<Setlog> findByUser(@Param("userId") String userId, @Param("limit") int limit);

    void insertEmotionTag(@Param("setlogId") String setlogId, @Param("tagCode") String tagCode);
}
