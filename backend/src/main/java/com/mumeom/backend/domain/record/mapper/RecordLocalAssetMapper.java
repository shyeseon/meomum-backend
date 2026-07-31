package com.mumeom.backend.domain.record.mapper;

import com.mumeom.backend.domain.record.entity.RecordLocalAsset;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface RecordLocalAssetMapper {

    void insert(RecordLocalAsset asset);

    void markMissing(@Param("userId") String userId, @Param("localKey") String localKey);
}
