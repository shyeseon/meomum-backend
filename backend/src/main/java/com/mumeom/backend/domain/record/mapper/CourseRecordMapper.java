package com.mumeom.backend.domain.record.mapper;

import com.mumeom.backend.domain.record.entity.CourseRecord;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Optional;

@Mapper
public interface CourseRecordMapper {

    void insert(CourseRecord record);

    Optional<CourseRecord> findByItemAndPhase(@Param("itineraryItemId") String itineraryItemId,
                                               @Param("recordPhase") String recordPhase);

    List<CourseRecord> findByTrip(@Param("tripId") String tripId);

    void insertEmotionTag(@Param("courseRecordId") String courseRecordId, @Param("tagCode") String tagCode);
}
