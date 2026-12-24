package com.ssafy.roomit.controller;

import com.ssafy.roomit.common.ApiResponse;
import com.ssafy.roomit.common.PageResponse;
import com.ssafy.roomit.config.ApiErrors;
import com.ssafy.roomit.config.JwtAuth;
import com.ssafy.roomit.dto.response.PreferenceResponse;
import com.ssafy.roomit.dto.response.RecommendationHistoryResponse;
import com.ssafy.roomit.service.PreferenceService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/users/me")
@RequiredArgsConstructor
@SecurityRequirement(name = "bearerAuth")
@Tag(name = "추천", description = "생성형 AI 인테리어 추천")
public class PreferenceController {

    private final PreferenceService preferenceService;
    private final JwtAuth jwtAuth;

    @GetMapping("/preference")
    @Operation(summary = "저장된 내 취향 조회",
            description = "로그인한 상태로 추천을 받으면 고른 방 분위기와 조건이 저장됩니다. 저장된 것이 없으면 404. Authorization: Bearer {JWT} 필요")
    @ApiErrors(404)
    public ResponseEntity<ApiResponse<PreferenceResponse>> getPreference(
            @Parameter(hidden = true) @RequestHeader(value = "Authorization", required = false) String authorization) {
        Long userId = jwtAuth.requireUserId(authorization);
        return ResponseEntity.ok(ApiResponse.success(preferenceService.getPreference(userId)));
    }

    @GetMapping("/recommendations")
    @Operation(summary = "내 추천 이력", description = "최신순. Authorization: Bearer {JWT} 필요")
    public ResponseEntity<ApiResponse<PageResponse<RecommendationHistoryResponse>>> getHistory(
            @Parameter(hidden = true) @RequestHeader(value = "Authorization", required = false) String authorization,
            @Parameter(description = "페이지(1부터)", example = "1") @RequestParam(defaultValue = "1") int page,
            @Parameter(description = "페이지 크기(1~100)", example = "20") @RequestParam(defaultValue = "20") int size) {
        Long userId = jwtAuth.requireUserId(authorization);
        return ResponseEntity.ok(ApiResponse.success(preferenceService.getHistory(userId, page, size)));
    }
}
