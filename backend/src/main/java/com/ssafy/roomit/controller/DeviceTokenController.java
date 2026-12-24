package com.ssafy.roomit.controller;

import com.ssafy.roomit.common.ApiResponse;
import com.ssafy.roomit.config.JwtAuth;
import com.ssafy.roomit.dto.request.DeviceTokenRequest;
import com.ssafy.roomit.service.DeviceTokenService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/users/me/device-token")
@RequiredArgsConstructor
@SecurityRequirement(name = "bearerAuth")
@Tag(name = "알림", description = "FCM 기기 토큰 등록 (F17)")
public class DeviceTokenController {

    private final DeviceTokenService deviceTokenService;
    private final JwtAuth jwtAuth;

    @PutMapping
    @Operation(summary = "내 기기의 FCM 토큰 등록·갱신", description = "앱 실행·로그인 때와 토큰이 바뀔 때(onNewToken) 호출하세요")
    public ResponseEntity<ApiResponse<Void>> register(
            @Parameter(hidden = true) @RequestHeader(value = "Authorization", required = false) String authorization,
            @Valid @RequestBody DeviceTokenRequest request) {
        Long userId = jwtAuth.requireUserId(authorization);
        deviceTokenService.register(userId, request.getFcmToken());
        return ResponseEntity.ok(ApiResponse.success(null));
    }
}
