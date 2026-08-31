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

    /** 소유자 검증까지 조건에 넣어 한 번에 지운다. FK가 전부 ON DELETE CASCADE라 하위 데이터(일정 항목,
     * 기록, 리포트, 셋로그 등)도 함께 삭제된다. */
    int delete(@Param("tripId") String tripId, @Param("userId") String userId);
}
