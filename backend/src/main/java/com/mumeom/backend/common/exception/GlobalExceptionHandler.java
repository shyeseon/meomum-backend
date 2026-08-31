package com.mumeom.backend.common.exception;

import com.mumeom.backend.common.response.ApiResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.resource.NoResourceFoundException;

/**
 * 절대 규칙: 개인정보(이메일·닉네임·점수·감정태그·후기)를 로그에 남기지 않는다.
 * 예외 로그에도 요청 바디 전체를 출력하지 않는다.
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<ApiResponse<Void>> handleBusiness(BusinessException e) {
        ErrorCode errorCode = e.errorCode();
        log.warn("business exception code={}", errorCode.name());
        return ResponseEntity.status(errorCode.status())
                .body(ApiResponse.fail(errorCode.name(), e.getMessage()));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiResponse<Void>> handleValidation(MethodArgumentNotValidException e) {
        String message = e.getBindingResult().getFieldErrors().stream()
                .findFirst()
                .map(fieldError -> fieldError.getField() + ": " + fieldError.getDefaultMessage())
                .orElse(ErrorCode.INVALID_INPUT.defaultMessage());
        return ResponseEntity.status(ErrorCode.INVALID_INPUT.status())
                .body(ApiResponse.fail(ErrorCode.INVALID_INPUT.name(), message));
    }

    // 매핑된 컨트롤러가 없는 경로(오탈자, 재배포 전 구버전 클라이언트 등)를 진짜 INTERNAL_ERROR와
    // 구분해준다 — 없으면 Spring 6.1+ 기본 동작상 이 예외도 아래 catch-all에 잡혀 500으로 둔갑한다.
    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<ApiResponse<Void>> handleNotFound(NoResourceFoundException e) {
        return ResponseEntity.status(ErrorCode.NOT_FOUND.status())
                .body(ApiResponse.fail(ErrorCode.NOT_FOUND.name(), "요청한 API 경로를 찾을 수 없습니다."));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiResponse<Void>> handleUnexpected(Exception e) {
        log.error("unexpected exception type={}", e.getClass().getSimpleName(), e);
        return ResponseEntity.status(ErrorCode.INTERNAL_ERROR.status())
                .body(ApiResponse.fail(ErrorCode.INTERNAL_ERROR.name(), ErrorCode.INTERNAL_ERROR.defaultMessage()));
    }
}
