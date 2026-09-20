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
        if (request.startDate() != null && request.endDate() != null && request.endDate().isBefore(request.startDate())) {
            throw new BusinessException(ErrorCode.INVALID_INPUT, "종료일은 시작일보다 빠를 수 없습니다.");
        }
        Trip trip = Trip.draft(Ulid.generate(), userId, request.tripTitle(), null, request.regionName(),
                null, "MANUAL", request.startDate(), request.endDate());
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

        // afterFacilityId가 있으면(특정 시설 카드에서 "이 시간에 추가하기"/"프로그램 추가"로 담은 경우)
        // 그 시설의 같은 Day 마지막 항목 바로 다음 자리로 끼워 넣는다. 없으면 기존처럼 맨 뒤(생성 시각 순)에 붙는다.
        if (request.afterFacilityId() != null) {
            reorderAfterFacility(tripId, request.dayNo(), item.getItineraryItemId(), request.afterFacilityId());
        }
        return item;
    }

    /** dayNo 안에서 newItemId를 afterFacilityId의 마지막 항목 바로 다음 자리로 옮기고, display_order를 다시 매긴다. */
    private void reorderAfterFacility(String tripId, int dayNo, String newItemId, String afterFacilityId) {
        List<TripItineraryItem> dayItems = itineraryItemMapper.findByTrip(tripId).stream()
                .filter(it -> it.getDayNo() == dayNo)
                .toList();

        TripItineraryItem newItem = dayItems.stream()
                .filter(it -> it.getItineraryItemId().equals(newItemId))
                .findFirst().orElseThrow();
        List<TripItineraryItem> others = dayItems.stream()
                .filter(it -> !it.getItineraryItemId().equals(newItemId))
                .toList();

        int insertAt = others.size();
        for (int i = 0; i < others.size(); i++) {
            if (afterFacilityId.equals(others.get(i).getFacilityId())) insertAt = i + 1;
        }

        List<TripItineraryItem> reordered = new java.util.ArrayList<>(others);
        reordered.add(insertAt, newItem);

        for (int i = 0; i < reordered.size(); i++) {
            itineraryItemMapper.updateDisplayOrder(reordered.get(i).getItineraryItemId(), i);
        }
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
        // DRAFT에서 "일정 완성하기"(PLANNED)로 넘어가는 시점부터는 날짜가 반드시 있어야 한다 —
        // 시설/프로그램에서 자동 생성된 트립은 날짜 없이 만들어질 수 있어서 이 시점에 한 번 더 막는다.
        if ("PLANNED".equals(nextStatus) && (trip.getStartDate() == null || trip.getEndDate() == null)) {
            throw new BusinessException(ErrorCode.INVALID_INPUT, "여행 날짜를 먼저 설정해야 일정을 완성할 수 있어요.");
        }
        tripMapper.updateStatus(tripId, nextStatus);
    }

    @Override
    @Transactional
    public void updateDates(String userId, String tripId, java.time.LocalDate startDate, java.time.LocalDate endDate) {
        getTrip(userId, tripId);
        if (startDate == null || endDate == null) {
            throw new BusinessException(ErrorCode.INVALID_INPUT, "시작일과 종료일을 모두 입력해야 합니다.");
        }
        if (endDate.isBefore(startDate)) {
            throw new BusinessException(ErrorCode.INVALID_INPUT, "종료일은 시작일보다 빠를 수 없습니다.");
        }
        tripMapper.updateDates(tripId, startDate, endDate);
    }

    @Override
    @Transactional
    public void deleteTrip(String userId, String tripId) {
        getTrip(userId, tripId);
        tripMapper.delete(tripId, userId);
    }
}
