package com.mumeom.backend.domain.trip.mapper;

import com.mumeom.backend.domain.trip.entity.Trip;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Optional;

@Mapper
public interface TripMapper {

    void insert(Trip trip);

    Optional<Trip> findByIdForUser(@Param("tripId") String tripId, @Param("userId") String userId);

    List<Trip> findByUser(@Param("userId") String userId, @Param("status") String status);

    void updateStatus(@Param("tripId") String tripId, @Param("status") String status);

    void updateDates(@Param("tripId") String tripId, @Param("startDate") java.time.LocalDate startDate,
                      @Param("endDate") java.time.LocalDate endDate);
}
