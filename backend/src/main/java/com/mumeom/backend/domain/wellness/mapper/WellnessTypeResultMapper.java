package com.mumeom.backend.domain.wellness.mapper;

import com.mumeom.backend.domain.wellness.entity.WellnessTypeResult;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.Optional;

@Mapper
public interface WellnessTypeResultMapper {

    void insert(WellnessTypeResult result);

    void clearCurrent(@Param("userId") String userId);

    Optional<WellnessTypeResult> findCurrent(@Param("userId") String userId);
}
