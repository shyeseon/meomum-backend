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
}
