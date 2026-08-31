package com.mumeom.backend.domain.trip.service.impl;

import com.mumeom.backend.common.exception.BusinessException;
import com.mumeom.backend.common.exception.ErrorCode;
import com.mumeom.backend.common.id.Ulid;
import com.mumeom.backend.domain.catalog.entity.Facility;
import com.mumeom.backend.domain.catalog.entity.Program;
import com.mumeom.backend.domain.catalog.mapper.FacilityMapper;
import com.mumeom.backend.domain.catalog.mapper.ProgramMapper;
import com.mumeom.backend.domain.trip.dto.CreateTripRequest;
import com.mumeom.backend.domain.trip.dto.ItineraryItemRequest;
import com.mumeom.backend.domain.trip.entity.Trip;
import com.mumeom.backend.domain.trip.entity.TripItineraryItem;
import com.mumeom.backend.domain.trip.mapper.TripItineraryItemMapper;
import com.mumeom.backend.domain.trip.mapper.TripMapper;
import com.mumeom.backend.domain.trip.service.TripService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Set;

@Service
public class TripServiceImpl implements TripService {

    private static final Set<String> VALID_TRANSITIONS_ANY_TO_CANCELLED = Set.of(
            "DRAFT", "PLANNED", "ONGOING");

    private final TripMapper tripMapper;
    private final TripItineraryItemMapper itineraryItemMapper;
    private final ProgramMapper programMapper;
    private final FacilityMapper facilityMapper;

    public TripServiceImpl(TripMapper tripMapper, TripItineraryItemMapper itineraryItemMapper,
                            ProgramMapper programMapper, FacilityMapper facilityMapper) {
        this.tripMapper = tripMapper;
        this.itineraryItemMapper = itineraryItemMapper;
        this.programMapper = programMapper;
        this.facilityMapper = facilityMapper;
    }

    @Override
    @Transactional
    public Trip createManual(String userId, CreateTripRequest request) {
        Trip trip = Trip.draft(Ulid.generate(), userId, request.tripTitle(), null, request.regionName(),
                null, "MANUAL");
        tripMapper.insert(trip);
        return trip;
    }

    @Override
    @Transactional
    public Trip createFromProgram(String userId, String programId) {
        Program program = programMapper.findById(programId)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND, "프로그램을 찾을 수 없습니다."));

        Trip trip = Trip.draft(Ulid.generate(), userId, program.getProgramName(), null, null,
                program.getWellnessType(), "PROGRAM");
        tripMapper.insert(trip);

        Facility facility = facilityMapper.findById(program.getFacilityId()).orElse(null);
        TripItineraryItem firstItem = new TripItineraryItem(
                Ulid.generate(), trip.getTripId(), userId, "PROGRAM", 1, null, null, 0,
                program.getProgramName(), facility != null ? facility.getBaseAddr() : null,
                facility != null ? facility.getFacilityName() : null, program.getWellnessType(),
                program.getProgramId(), program.getFacilityId(),
                facility != null ? facility.getMapX() : null, facility != null ? facility.getMapY() : null,
                null, Instant.now());
        itineraryItemMapper.insert(firstItem);
        return trip;
    }

    @Override
    @Transactional
    public Trip createFromFacility(String userId, String facilityId) {
        Facility facility = facilityMapper.findById(facilityId)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND, "시설을 찾을 수 없습니다."));

        Trip trip = Trip.draft(Ulid.generate(), userId, facility.getFacilityName(), null, null,
                facility.getWellnessType(), "MANUAL");
        tripMapper.insert(trip);

        // 등록된 프로그램이 없는 시설이라 program_id는 비우고 TOUR_SPOT으로 담는다 — 측정(전/후 4축)은
        // item_type=PROGRAM에만 붙으므로, 이 항목은 리포트의 코스 카드 대상에서는 빠진다.
        TripItineraryItem firstItem = new TripItineraryItem(
                Ulid.generate(), trip.getTripId(), userId, "TOUR_SPOT", 1, null, null, 0,
                facility.getFacilityName(), facility.getBaseAddr(), null, facility.getWellnessType(),
                null, facility.getFacilityId(), null, null, null, Instant.now());
        itineraryItemMapper.insert(firstItem);
        return trip;
    }

    @Override
    public Trip getTrip(String userId, String tripId) {
        return tripMapper.findByIdForUser(tripId, userId)
                .orElseThrow(() -> new BusinessException(ErrorCode.TRIP_NOT_FOUND));
    }

    @Override
    public List<Trip> getMyTrips(String userId, String status) {
        return tripMapper.findByUser(userId, status);
    }

    @Override
    public List<TripItineraryItem> getTimeline(String userId, String tripId) {
        getTrip(userId, tripId);
        return itineraryItemMapper.findByTrip(tripId);
    }

    @Override
    @Transactional
    public TripItineraryItem addItineraryItem(String userId, String tripId, ItineraryItemRequest request) {
        getTrip(userId, tripId);

        // facilityId가 있으면 시설명·주소·좌표를 스냅샷으로 채워둔다 — 타임라인 화면이 시설 단위로
        // 항목을 묶어 보여주려면(같은 시설의 여러 프로그램을 한 카드로) 시설명이 꼭 필요하다.
        String facilityNameSnapshot = null;
        String addressSnapshot = request.addressSnapshot();
        java.math.BigDecimal mapX = request.mapX();
        java.math.BigDecimal mapY = request.mapY();
        if (request.facilityId() != null) {
            Facility facility = facilityMapper.findById(request.facilityId()).orElse(null);
            if (facility != null) {
                facilityNameSnapshot = facility.getFacilityName();
                if (addressSnapshot == null) addressSnapshot = facility.getBaseAddr();
                if (mapX == null) mapX = facility.getMapX();
                if (mapY == null) mapY = facility.getMapY();
            }
        }

        TripItineraryItem item = new TripItineraryItem(
                Ulid.generate(), tripId, userId, request.itemType(), request.dayNo(),
                request.startTime(), request.endTime(), 0, request.titleSnapshot(),
                addressSnapshot, facilityNameSnapshot, null, request.programId(), request.facilityId(),
                mapX, mapY, request.memo(), Instant.now());
        itineraryItemMapper.insert(item);
        return item;
    }

    @Override
    @Transactional
    public void removeItineraryItem(String userId, String tripId, String itineraryItemId) {
        getTrip(userId, tripId);
        itineraryItemMapper.delete(itineraryItemId, userId);
    }

    @Override
    @Transactional
    public void transitionStatus(String userId, String tripId, String nextStatus) {
        Trip trip = getTrip(userId, tripId);
        if ("CANCELLED".equals(nextStatus) && !VALID_TRANSITIONS_ANY_TO_CANCELLED.contains(trip.getStatus())) {
            throw new BusinessException(ErrorCode.CONFLICT, "이미 종료되었거나 취소된 여행입니다.");
        }
        tripMapper.updateStatus(tripId, nextStatus);
    }

    @Override
    @Transactional
    public void deleteTrip(String userId, String tripId) {
        getTrip(userId, tripId);
        tripMapper.delete(tripId, userId);
    }
}
