package com.mumeom.backend.domain.account.controller;

import com.mumeom.backend.common.response.ApiResponse;
import com.mumeom.backend.domain.account.dto.KakaoLoginRequest;
import com.mumeom.backend.domain.account.dto.KakaoTokenLoginRequest;
import com.mumeom.backend.domain.account.dto.LoginRequest;
import com.mumeom.backend.domain.account.dto.RefreshRequest;
import com.mumeom.backend.domain.account.dto.SignupRequest;
import com.mumeom.backend.domain.account.dto.TokenPairResponse;
import com.mumeom.backend.domain.account.service.AuthService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/signup")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<Void> signup(@RequestBody @Valid SignupRequest request) {
        authService.signup(request);
        return ApiResponse.ok();
    }

    @PostMapping("/login")
    public ApiResponse<TokenPairResponse> login(@RequestBody @Valid LoginRequest request, HttpServletRequest httpRequest) {
        TokenPairResponse tokens = authService.login(
                request.email(), request.password(),
                httpRequest.getHeader("X-Device-Label"),
                httpRequest.getHeader("User-Agent"),
                httpRequest.getRemoteAddr());
        return ApiResponse.ok(tokens);
    }

    /** 웹(Vue)에서 쓰는 인가코드 흐름. */
    @PostMapping("/kakao")
    public ApiResponse<TokenPairResponse> loginWithKakao(@RequestBody @Valid KakaoLoginRequest request,
                                                           HttpServletRequest httpRequest) {
        TokenPairResponse tokens = authService.loginWithKakao(
                request.code(), request.redirectUri(),
                httpRequest.getHeader("X-Device-Label"),
                httpRequest.getHeader("User-Agent"),
                httpRequest.getRemoteAddr());
        return ApiResponse.ok(tokens);
    }

    /** 네이티브 앱(RN)에서 쓰는 흐름 — 카카오 SDK 앱 전환 로그인으로 클라이언트가 이미 액세스 토큰을 들고 있다. */
    @PostMapping("/kakao/token")
    public ApiResponse<TokenPairResponse> loginWithKakaoToken(@RequestBody @Valid KakaoTokenLoginRequest request,
                                                                HttpServletRequest httpRequest) {
        TokenPairResponse tokens = authService.loginWithKakaoAccessToken(
                request.accessToken(),
                httpRequest.getHeader("X-Device-Label"),
                httpRequest.getHeader("User-Agent"),
                httpRequest.getRemoteAddr());
        return ApiResponse.ok(tokens);
    }

    @PostMapping("/refresh")
    public ApiResponse<TokenPairResponse> refresh(@RequestBody @Valid RefreshRequest request) {
        return ApiResponse.ok(authService.refresh(request.refreshToken()));
    }

    @PostMapping("/logout")
    public ApiResponse<Void> logout(@RequestBody @Valid RefreshRequest request) {
        authService.logout(request.refreshToken());
        return ApiResponse.ok();
    }
}
