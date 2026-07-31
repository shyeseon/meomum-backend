package com.mumeom.backend.domain.wellness.mapper;

import com.mumeom.backend.domain.wellness.entity.DailyWellness;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Mapper
public interface DailyWellnessMapper {

    void upsert(DailyWellness dailyWellness);

    Optional<DailyWellness> findByUserAndDate(@Param("userId") String userId, @Param("recordDate") LocalDate recordDate);

    List<DailyWellness> findRecentByUser(@Param("userId") String userId, @Param("limit") int limit);
}
