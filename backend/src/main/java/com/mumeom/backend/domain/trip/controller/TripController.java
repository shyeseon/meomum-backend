package com.mumeom.backend.domain.trip.controller;

import com.mumeom.backend.common.response.ApiResponse;
import com.mumeom.backend.common.security.UserPrincipal;
import com.mumeom.backend.domain.trip.dto.*;
import com.mumeom.backend.domain.trip.service.TripService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/trips")
public class TripController {

    private final TripService tripService;

    public TripController(TripService tripService) {
        this.tripService = tripService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<TripResponse> createManual(@AuthenticationPrincipal UserPrincipal principal,
                                                   @RequestBody @Valid CreateTripRequest request) {
        return ApiResponse.ok(TripResponse.from(tripService.createManual(principal.userId(), request)));
    }

    @PostMapping("/from-program/{programId}")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<TripResponse> createFromProgram(@AuthenticationPrincipal UserPrincipal principal,
                                                        @PathVariable String programId) {
        return ApiResponse.ok(TripResponse.from(tripService.createFromProgram(principal.userId(), programId)));
    }

    /** 등록된 프로그램이 없는 시설도 그 시설 자체를 일정에 담을 수 있게 한다. */
    @PostMapping("/from-facility/{facilityId}")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<TripResponse> createFromFacility(@AuthenticationPrincipal UserPrincipal principal,
                                                         @PathVariable String facilityId) {
        return ApiResponse.ok(TripResponse.from(tripService.createFromFacility(principal.userId(), facilityId)));
    }

    @GetMapping
    public ApiResponse<List<TripResponse>> getMyTrips(@AuthenticationPrincipal UserPrincipal principal,
                                                       @RequestParam(required = false) String status) {
        List<TripResponse> response = tripService.getMyTrips(principal.userId(), status)
                .stream().map(TripResponse::from).toList();
        return ApiResponse.ok(response);
    }

    @GetMapping("/{tripId}")
    public ApiResponse<TripResponse> getTrip(@AuthenticationPrincipal UserPrincipal principal,
                                              @PathVariable String tripId) {
        return ApiResponse.ok(TripResponse.from(tripService.getTrip(principal.userId(), tripId)));
    }

    @GetMapping("/{tripId}/items")
    public ApiResponse<List<ItineraryItemResponse>> getTimeline(@AuthenticationPrincipal UserPrincipal principal,
                                                                 @PathVariable String tripId) {
        List<ItineraryItemResponse> response = tripService.getTimeline(principal.userId(), tripId)
                .stream().map(ItineraryItemResponse::from).toList();
        return ApiResponse.ok(response);
    }

    @PostMapping("/{tripId}/items")
    public ApiResponse<ItineraryItemResponse> addItem(@AuthenticationPrincipal UserPrincipal principal,
                                                       @PathVariable String tripId,
                                                       @RequestBody @Valid ItineraryItemRequest request) {
        return ApiResponse.ok(ItineraryItemResponse.from(
                tripService.addItineraryItem(principal.userId(), tripId, request)));
    }

    @DeleteMapping("/{tripId}/items/{itineraryItemId}")
    public ApiResponse<Void> removeItem(@AuthenticationPrincipal UserPrincipal principal,
                                         @PathVariable String tripId, @PathVariable String itineraryItemId) {
        tripService.removeItineraryItem(principal.userId(), tripId, itineraryItemId);
        return ApiResponse.ok();
    }

    @PatchMapping("/{tripId}/status")
    public ApiResponse<Void> updateStatus(@AuthenticationPrincipal UserPrincipal principal,
                                           @PathVariable String tripId,
                                           @RequestBody Map<String, String> body) {
        tripService.transitionStatus(principal.userId(), tripId, body.get("status"));
        return ApiResponse.ok();
    }

    @PatchMapping("/{tripId}/dates")
    public ApiResponse<Void> updateDates(@AuthenticationPrincipal UserPrincipal principal,
                                          @PathVariable String tripId,
                                          @RequestBody Map<String, java.time.LocalDate> body) {
        tripService.updateDates(principal.userId(), tripId, body.get("startDate"), body.get("endDate"));
        return ApiResponse.ok();
    }

    @DeleteMapping("/{tripId}")
    public ApiResponse<Void> deleteTrip(@AuthenticationPrincipal UserPrincipal principal,
                                         @PathVariable String tripId) {
        tripService.deleteTrip(principal.userId(), tripId);
        return ApiResponse.ok();
    }
}
