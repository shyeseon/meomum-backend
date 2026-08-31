package com.mumeom.backend.domain.trip.mapper;

import com.mumeom.backend.domain.trip.entity.TripItineraryItem;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Optional;

@Mapper
public interface TripItineraryItemMapper {

    void insert(TripItineraryItem item);

    Optional<TripItineraryItem> findById(@Param("itineraryItemId") String itineraryItemId);

    List<TripItineraryItem> findByTrip(@Param("tripId") String tripId);

    void delete(@Param("itineraryItemId") String itineraryItemId, @Param("userId") String userId);

    /** 같은 Day 안에서 항목을 특정 시설 다음 자리로 끼워 넣을 때, 전체 표시 순서를 다시 매긴다. */
    void updateDisplayOrder(@Param("itineraryItemId") String itineraryItemId, @Param("displayOrder") int displayOrder);
}
