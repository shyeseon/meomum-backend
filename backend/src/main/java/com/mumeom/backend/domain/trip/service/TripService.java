package com.mumeom.backend.domain.trip.service;

import com.mumeom.backend.domain.trip.dto.CreateTripRequest;
import com.mumeom.backend.domain.trip.dto.ItineraryItemRequest;
import com.mumeom.backend.domain.trip.entity.Trip;
import com.mumeom.backend.domain.trip.entity.TripItineraryItem;

import java.time.LocalDate;
import java.util.List;

public interface TripService {

    /** 직접 생성 — MY에서 "새 일정 만들기". 빈 상태에서 시작한다. */
    Trip createManual(String userId, CreateTripRequest request);

    /** 자동 생성 — 시설 상세에서 "이 프로그램으로 일정 짜주기". 템플릿 기반으로 코스가 채워진다. */
    Trip createFromProgram(String userId, String programId);

    /** 자동 생성 — 등록된 프로그램이 없는 시설도 그 시설 자체를 방문 일정으로 담을 수 있다. */
    Trip createFromFacility(String userId, String facilityId);

    Trip getTrip(String userId, String tripId);

    List<Trip> getMyTrips(String userId, String status);

    List<TripItineraryItem> getTimeline(String userId, String tripId);

    TripItineraryItem addItineraryItem(String userId, String tripId, ItineraryItemRequest request);

    void removeItineraryItem(String userId, String tripId, String itineraryItemId);

    /** DRAFT -> PLANNED -> ONGOING -> COMPLETED, 어느 단계에서든 -> CANCELLED. REPORTED는 존재하지 않는 상태다. */
    void transitionStatus(String userId, String tripId, String nextStatus);

    /** 생성 시 안 정했거나 나중에 바꾸는 여행 시작일/종료일. 둘 다 필수 — 날짜 없는 여행으로 되돌릴 수는 없다. */
    void updateDates(String userId, String tripId, LocalDate startDate, LocalDate endDate);

    /** 일정을 완전히 삭제한다. 하위 일정 항목/기록/리포트/셋로그는 FK CASCADE로 함께 삭제된다. */
    void deleteTrip(String userId, String tripId);
}
