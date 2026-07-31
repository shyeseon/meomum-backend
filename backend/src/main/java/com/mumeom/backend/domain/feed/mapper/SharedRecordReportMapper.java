package com.mumeom.backend.domain.feed.mapper;

import com.mumeom.backend.domain.feed.entity.SharedRecordReport;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface SharedRecordReportMapper {

    void insert(SharedRecordReport report);
}
