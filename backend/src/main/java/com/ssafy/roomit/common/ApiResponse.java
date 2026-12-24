package com.ssafy.roomit.common;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;

/**
 * 팀 응답 규칙(노션)에 맞춘 공통 응답.
 *   성공: { "status": 200, "message": "success", "data": {...} }
 *   에러: { "status": 404, "message": "...", "data": null, "error": { "code": "NOT_FOUND", "message": "..." } }
 * 기존 필드(status, message, data)는 그대로 두고 error 만 에러일 때 추가했습니다. 기존 화면 코드는 그대로 동작합니다.
 */
@Getter
public class ApiResponse<T> {
    @Schema(description = "HTTP 상태 코드와 같은 값", example = "200")
    private final int status;
    @Schema(description = "결과 메시지", example = "success")
    private final String message;
    @Schema(description = "응답 내용")
    private final T data;

    @Schema(hidden = true) // 오류 응답에만 있어서 명세의 성공 응답에서는 숨깁니다
    @JsonInclude(JsonInclude.Include.NON_NULL)
    private final ErrorBody error;

    public ApiResponse(int status, String message, T data) {
        this(status, message, data, null);
    }

    public ApiResponse(int status, String message, T data, ErrorBody error) {
        this.status = status;
        this.message = message;
        this.data = data;
        this.error = error;
    }

    @Getter
    public static class ErrorBody {
        private final String code;
        private final String message;

        public ErrorBody(String code, String message) {
            this.code = code;
            this.message = message;
        }
    }

    public static <T> ApiResponse<T> success(T data) {
        return new ApiResponse<>(200, "success", data);
    }

    public static <T> ApiResponse<T> success(String message, T data) {
        return new ApiResponse<>(200, message, data);
    }

    public static <T> ApiResponse<T> created(T data) {
        return new ApiResponse<>(201, "created", data);
    }

    /** 기존 호출 호환용: 상태 코드에서 에러 코드를 정합니다 */
    public static ApiResponse<Void> error(int status, String message) {
        return error(status, defaultCode(status), message);
    }

    public static ApiResponse<Void> error(int status, String code, String message) {
        return new ApiResponse<>(status, message, null, new ErrorBody(code, message));
    }

    private static String defaultCode(int status) {
        return switch (status) {
            case 400 -> "INVALID_REQUEST";
            case 401 -> "UNAUTHORIZED";
            case 404 -> "NOT_FOUND";
            default -> status >= 500 ? "INTERNAL_ERROR" : "ERROR";
        };
    }
}
