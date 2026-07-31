package com.mumeom.backend.domain.catalog.mapper;

import com.mumeom.backend.domain.catalog.entity.Bookmark;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface BookmarkMapper {

    void insert(Bookmark bookmark);

    void delete(@Param("userId") String userId, @Param("targetType") String targetType, @Param("targetId") String targetId);

    List<Bookmark> findByUser(@Param("userId") String userId);

    boolean exists(@Param("userId") String userId, @Param("targetType") String targetType, @Param("targetId") String targetId);
}
