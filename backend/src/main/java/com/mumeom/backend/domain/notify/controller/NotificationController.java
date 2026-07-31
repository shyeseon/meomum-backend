package com.mumeom.backend.domain.notify.controller;

import com.mumeom.backend.common.response.ApiResponse;
import com.mumeom.backend.common.security.UserPrincipal;
import com.mumeom.backend.domain.notify.dto.NotificationResponse;
import com.mumeom.backend.domain.notify.service.NotificationService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/notifications")
public class NotificationController {

    private final NotificationService notificationService;

    public NotificationController(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @GetMapping
    public ApiResponse<List<NotificationResponse>> getUnread(@AuthenticationPrincipal UserPrincipal principal,
                                                               @RequestParam(defaultValue = "50") int limit) {
        List<NotificationResponse> response = notificationService.getUnread(principal.userId(), limit)
                .stream().map(NotificationResponse::from).toList();
        return ApiResponse.ok(response);
    }

    @PatchMapping("/{notificationId}/read")
    public ApiResponse<Void> markRead(@AuthenticationPrincipal UserPrincipal principal,
                                       @PathVariable String notificationId) {
        notificationService.markRead(principal.userId(), notificationId);
        return ApiResponse.ok();
    }
}
