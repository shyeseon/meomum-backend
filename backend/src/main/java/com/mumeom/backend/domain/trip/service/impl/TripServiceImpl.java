package com.mumeom.backend.domain.trip.service.impl;

import com.mumeom.backend.common.exception.BusinessException;
import com.mumeom.backend.common.exception.ErrorCode;
import com.mumeom.backend.common.id.Ulid;
import com.mumeom.backend.domain.catalog.entity.Program;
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

    public TripServiceImpl(TripMapper tripMapper, TripItineraryItemMapper itineraryItemMapper,
                            ProgramMapper programMapper) {
        this.tripMapper = tripMapper;
        this.itineraryItemMapper = itineraryItemMapper;
        this.programMapper = programMapper;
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

        TripItineraryItem firstItem = new TripItineraryItem(
                Ulid.generate(), trip.getTripId(), userId, "PROGRAM", 1, null, null, 0,
                program.getProgramName(), null, null, program.getWellnessType(),
                program.getProgramId(), program.getFacilityId(), null, null, null, Instant.now());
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
        TripItineraryItem item = new TripItineraryItem(
                Ulid.generate(), tripId, userId, request.itemType(), request.dayNo(),
                request.startTime(), request.endTime(), 0, request.titleSnapshot(),
                null, null, null, request.programId(), request.facilityId(), null, null,
                request.memo(), Instant.now());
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
}
