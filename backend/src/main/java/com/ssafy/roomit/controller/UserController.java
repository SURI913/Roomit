package com.ssafy.roomit.controller;

import com.ssafy.roomit.common.ApiResponse;
import com.ssafy.roomit.config.JwtAuth;
import com.ssafy.roomit.dto.request.LoginRequest;
import com.ssafy.roomit.dto.request.SignupRequest;
import com.ssafy.roomit.dto.request.UserUpdateRequest;
import com.ssafy.roomit.dto.response.LoginResponse;
import com.ssafy.roomit.dto.response.UserResponse;
import com.ssafy.roomit.service.DeviceTokenService;
import com.ssafy.roomit.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping
@RequiredArgsConstructor
@Tag(name = "회원", description = "회원가입·로그인·회원정보 API")
public class UserController {

    private final UserService userService;
    private final DeviceTokenService deviceTokenService;
    private final JwtAuth jwtAuth;

    @PostMapping("/auth/signup")
    @Operation(summary = "회원가입")
    @ResponseStatus(HttpStatus.CREATED)
    public ResponseEntity<ApiResponse<UserResponse>> signup(@Valid @RequestBody SignupRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.created(userService.signup(request)));
    }

    @PostMapping("/auth/login")
    @Operation(summary = "로그인", description = "응답의 토큰을 이후 요청 헤더에 Authorization: Bearer {토큰} 으로 넣습니다")
    public ResponseEntity<ApiResponse<LoginResponse>> login(@Valid @RequestBody LoginRequest request) {
        return ResponseEntity.ok(ApiResponse.success(userService.login(request)));
    }

    @GetMapping("/users/me")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(summary = "내 정보 조회", description = "Authorization: Bearer {JWT} 필요")
    public ResponseEntity<ApiResponse<UserResponse>> getMe(
            @Parameter(hidden = true) @RequestHeader(value = "Authorization", required = false) String authorization) {
        Long userId = jwtAuth.requireUserId(authorization);
        return ResponseEntity.ok(ApiResponse.success(userService.getUserById(userId)));
    }

    @DeleteMapping("/auth/logout")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(summary = "로그아웃",
            description = "성공하면 204(본문 없음). 이 사용자의 FCM 기기 토큰을 지워 알림을 멈춥니다. 앱은 저장한 JWT를 지우세요")
    public ResponseEntity<Void> logout(
            @Parameter(hidden = true) @RequestHeader(value = "Authorization", required = false) String authorization) {
        Long userId = jwtAuth.requireUserId(authorization);
        deviceTokenService.removeAll(userId);
        return ResponseEntity.noContent().build();
    }

    @PutMapping("/users/me")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(summary = "내 정보 수정", description = "이름·이메일을 바꿉니다. Authorization: Bearer {JWT} 필요")
    public ResponseEntity<ApiResponse<UserResponse>> updateMe(
            @Parameter(hidden = true) @RequestHeader(value = "Authorization", required = false) String authorization,
            @Valid @RequestBody UserUpdateRequest request) {
        Long userId = jwtAuth.requireUserId(authorization);
        return ResponseEntity.ok(ApiResponse.success(userService.updateMe(userId, request)));
    }
}
