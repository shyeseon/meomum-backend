package com.mumeom.backend.domain.record.mapper;

import com.mumeom.backend.domain.record.entity.TripRecord;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Optional;

@Mapper
public interface TripRecordMapper {

    void insert(TripRecord record);

    Optional<TripRecord> findByTripAndPhase(@Param("tripId") String tripId, @Param("recordPhase") String recordPhase);

    List<TripRecord> findByTrip(@Param("tripId") String tripId);
}
