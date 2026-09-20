package com.mumeom.backend.domain.catalog.controller;

import com.mumeom.backend.common.response.ApiResponse;
import com.mumeom.backend.domain.catalog.dto.NearbyProgramResponse;
import com.mumeom.backend.domain.catalog.dto.ProgramDetailResponse;
import com.mumeom.backend.domain.catalog.dto.ProgramResponse;
import com.mumeom.backend.domain.catalog.service.ProgramService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/programs")
public class ProgramController {

    private final ProgramService programService;

    public ProgramController(ProgramService programService) {
        this.programService = programService;
    }

    /** facilityId(이미 일정에 담은 프로그램의 시설) 기준 반경 내 다른 프로그램을 거리순으로 준다(3km→부족하면 5km).
     * 경로가 /{programId}와 겹치지 않도록 리터럴 세그먼트라 우선 매칭된다. */
    @GetMapping("/nearby")
    public ApiResponse<List<NearbyProgramResponse>> getNearby(@RequestParam String facilityId) {
        return ApiResponse.ok(programService.getNearby(facilityId));
    }

    @GetMapping("/{programId}")
    public ApiResponse<ProgramDetailResponse> getDetail(@PathVariable String programId) {
        return ApiResponse.ok(ProgramDetailResponse.from(programService.getById(programId)));
    }

    @GetMapping
    public ApiResponse<List<ProgramResponse>> getByFacility(@RequestParam String facilityId) {
        List<ProgramResponse> response = programService.getSelectableByFacility(facilityId)
                .stream().map(ProgramResponse::from).toList();
        return ApiResponse.ok(response);
    }
}
