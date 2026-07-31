package com.mumeom.backend.domain.batch.mapper;

import com.mumeom.backend.domain.batch.entity.ApiSyncLog;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface ApiSyncLogMapper {

    void insert(ApiSyncLog log);
}
