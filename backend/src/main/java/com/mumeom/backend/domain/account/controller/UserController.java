package com.mumeom.backend.domain.account.controller;

import com.mumeom.backend.common.response.ApiResponse;
import com.mumeom.backend.common.security.UserPrincipal;
import com.mumeom.backend.domain.account.dto.UpdateProfileRequest;
import com.mumeom.backend.domain.account.dto.UserProfileResponse;
import com.mumeom.backend.domain.account.service.UserService;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping("/me")
    public ApiResponse<UserProfileResponse> getMyProfile(@AuthenticationPrincipal UserPrincipal principal) {
        return ApiResponse.ok(UserProfileResponse.from(userService.getActiveUser(principal.userId())));
    }

    @PatchMapping("/me")
    public ApiResponse<Void> updateMyProfile(@AuthenticationPrincipal UserPrincipal principal,
                                              @RequestBody @Valid UpdateProfileRequest request) {
        userService.updateProfile(principal.userId(), request);
        return ApiResponse.ok();
    }

    @DeleteMapping("/me")
    public ApiResponse<Void> withdraw(@AuthenticationPrincipal UserPrincipal principal) {
        userService.withdraw(principal.userId());
        return ApiResponse.ok();
    }
}
