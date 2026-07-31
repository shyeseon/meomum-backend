package com.mumeom.backend.domain.record.controller;

import com.mumeom.backend.common.response.ApiResponse;
import com.mumeom.backend.common.security.UserPrincipal;
import com.mumeom.backend.domain.record.dto.SetlogRequest;
import com.mumeom.backend.domain.record.dto.SetlogResponse;
import com.mumeom.backend.domain.record.service.SetlogService;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/setlogs")
public class SetlogController {

    private final SetlogService setlogService;

    public SetlogController(SetlogService setlogService) {
        this.setlogService = setlogService;
    }

    @PostMapping
    public ApiResponse<SetlogResponse> create(@AuthenticationPrincipal UserPrincipal principal,
                                               @RequestBody @Valid SetlogRequest request) {
        return ApiResponse.ok(SetlogResponse.from(setlogService.create(principal.userId(), request)));
    }

    @GetMapping
    public ApiResponse<List<SetlogResponse>> getMine(@AuthenticationPrincipal UserPrincipal principal,
                                                      @RequestParam(defaultValue = "50") int limit) {
        List<SetlogResponse> response = setlogService.getMine(principal.userId(), limit)
                .stream().map(SetlogResponse::from).toList();
        return ApiResponse.ok(response);
    }
}
