package com.mumeom.backend.domain.catalog.controller;

import com.mumeom.backend.common.response.ApiResponse;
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

    @GetMapping("/{programId}")
    public ApiResponse<ProgramResponse> getDetail(@PathVariable String programId) {
        return ApiResponse.ok(ProgramResponse.from(programService.getById(programId)));
    }

    @GetMapping
    public ApiResponse<List<ProgramResponse>> getByFacility(@RequestParam String facilityId) {
        List<ProgramResponse> response = programService.getSelectableByFacility(facilityId)
                .stream().map(ProgramResponse::from).toList();
        return ApiResponse.ok(response);
    }
}
