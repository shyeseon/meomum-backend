package com.mumeom.backend.domain.record.controller;

import com.mumeom.backend.common.response.ApiResponse;
import com.mumeom.backend.common.security.UserPrincipal;
import com.mumeom.backend.common.storage.PhotoStorageService;
import com.mumeom.backend.domain.record.dto.PhotoUploadUrlResponse;
import com.mumeom.backend.domain.record.dto.SetlogRequest;
import com.mumeom.backend.domain.record.dto.SetlogResponse;
import com.mumeom.backend.domain.record.entity.Setlog;
import com.mumeom.backend.domain.record.service.SetlogService;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/setlogs")
public class SetlogController {

    private final SetlogService setlogService;
    private final PhotoStorageService photoStorageService;

    public SetlogController(SetlogService setlogService, PhotoStorageService photoStorageService) {
        this.setlogService = setlogService;
        this.photoStorageService = photoStorageService;
    }

    /**
     * 일정 후기 사진을 S3에 직접 올릴 수 있는 presigned URL을 발급한다. 프론트엔드는 이 URL로 사진을
     * 직접 PUT하고, 응답의 objectKey를 create/update 요청의 photoObjectKey로 실어 보낸다 —
     * 사진 바이너리 자체는 이 API를 거치지 않는다(AGENTS.md 절대규칙 2번).
     */
    @PostMapping("/photo-upload-url")
    public ApiResponse<PhotoUploadUrlResponse> getPhotoUploadUrl(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestParam(defaultValue = "image/jpeg") String contentType) {
        var presigned = photoStorageService.createSetlogPhotoUploadUrl(principal.userId(), contentType);
        return ApiResponse.ok(new PhotoUploadUrlResponse(presigned.uploadUrl(), presigned.objectKey(), presigned.photoUrl()));
    }

    @PostMapping
    public ApiResponse<SetlogResponse> create(@AuthenticationPrincipal UserPrincipal principal,
                                               @RequestBody @Valid SetlogRequest request) {
        return ApiResponse.ok(toResponse(setlogService.create(principal.userId(), request)));
    }

    @GetMapping
    public ApiResponse<List<SetlogResponse>> getMine(@AuthenticationPrincipal UserPrincipal principal,
                                                      @RequestParam(defaultValue = "50") int limit) {
        List<SetlogResponse> response = setlogService.getMine(principal.userId(), limit)
                .stream().map(this::toResponse).toList();
        return ApiResponse.ok(response);
    }

    @GetMapping("/{setlogId}")
    public ApiResponse<SetlogResponse> getOne(@AuthenticationPrincipal UserPrincipal principal,
                                               @PathVariable String setlogId) {
        return ApiResponse.ok(toResponse(setlogService.getOne(principal.userId(), setlogId)));
    }

    @PutMapping("/{setlogId}")
    public ApiResponse<SetlogResponse> update(@AuthenticationPrincipal UserPrincipal principal,
                                               @PathVariable String setlogId,
                                               @RequestBody @Valid SetlogRequest request) {
        return ApiResponse.ok(toResponse(setlogService.update(principal.userId(), setlogId, request)));
    }

    private SetlogResponse toResponse(Setlog entity) {
        String photoUrl = photoStorageService.publicUrl(entity.getPhotoObjectKey());
        return SetlogResponse.from(entity, photoUrl);
    }
}
