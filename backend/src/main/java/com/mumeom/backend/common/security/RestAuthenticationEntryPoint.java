package com.mumeom.backend.common.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.mumeom.backend.common.response.ApiResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.MediaType;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.stereotype.Component;

import java.io.IOException;

/**
 * 인증되지 않은 요청이 보호된 API에 닿았을 때 Spring Security 기본값(403 Forbidden) 대신 401을 내려준다.
 * 기본값(Http403ForbiddenEntryPoint)을 그대로 두면, access token이 만료되어 인증이 안 잡힌 요청도
 * 403으로 나가버린다. 프론트(http.js)의 리프레시 재시도 로직은 401에서만 동작하므로, 403이 나가면
 * 만료된 토큰을 영영 재발급받지 못하고 재로그인 전까지 계속 실패한다.
 */
@Component
public class RestAuthenticationEntryPoint implements AuthenticationEntryPoint {

    // 이 시점의 스프링 컨텍스트에선 Jackson 자동 설정 ObjectMapper 빈을 안정적으로 주입받기 어려워
    // (Security 필터체인 구성이 다른 자동 설정보다 먼저 평가될 수 있음), 이 프로젝트의 다른 HTTP
    // 클라이언트들(ClaudeReportClient 등)과 같은 방식으로 로컬 인스턴스를 직접 만들어 쓴다.
    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    @Override
    public void commence(HttpServletRequest request, HttpServletResponse response,
                          AuthenticationException authException) throws IOException {
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding("UTF-8");
        response.getWriter().write(OBJECT_MAPPER.writeValueAsString(ApiResponse.fail("UNAUTHORIZED", "인증이 필요합니다.")));
    }
}
