package com.ssafy.roomit.controller;

import com.ssafy.roomit.common.ApiResponse;
import com.ssafy.roomit.config.JwtAuth;
import com.ssafy.roomit.dto.request.RecommendRequest;
import com.ssafy.roomit.dto.response.RecommendResponse;
import com.ssafy.roomit.service.PreferenceService;
import com.ssafy.roomit.service.RecommendService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@Slf4j
@Tag(name = "추천", description = "생성형 AI 인테리어 추천")
@RestController
@RequestMapping("/ai/interior-recommend")
@RequiredArgsConstructor
public class RecommendController {

    private final RecommendService recommendService;
    private final PreferenceService preferenceService;
    private final JwtAuth jwtAuth;

    @Operation(summary = "인테리어 가구 추천",
            description = "방 정보·스타일·온디바이스 분류 라벨을 받아 DB에 있는 상품 중에서 추천합니다. "
                    + "필요한 가구(furnitureNeeds)를 보내면 그 종류만 추천하고, 예산 안에 없으면 안내 문구와 함께 예산에 가까운 같은 종류 상품을 보여 줍니다. "
                    + "AI 응답의 상품 ID는 서버가 DB와 대조해 검증하고, 없는 ID는 버립니다. "
                    + "Authorization: Bearer {JWT}를 함께 보내면 고른 방 분위기(styleTags)와 조건을 내 취향으로, "
                    + "추천 결과를 추천 이력으로 저장합니다(GET /users/me/preference, /users/me/recommendations로 조회). "
                    + "토큰 없이 보내면 저장 없이 추천만 하고, 잘못된 토큰이면 401입니다.")
    @SecurityRequirement(name = "bearerAuth")
    @PostMapping
    public ResponseEntity<ApiResponse<RecommendResponse>> recommend(
            @Parameter(hidden = true) @RequestHeader(value = "Authorization", required = false) String authorization,
            @Valid @RequestBody RecommendRequest request) {
        Long userId = (authorization == null || authorization.isBlank()) ? null : jwtAuth.requireUserId(authorization);
        RecommendResponse response = recommendService.recommend(request);
        if (userId != null) {
            try {
                preferenceService.save(userId, request, response);
            } catch (Exception e) {
                // 저장이 실패해도 추천 결과는 돌려줍니다
                log.error("취향·추천 이력 저장 실패 userId={}", userId, e);
            }
        }
        return ResponseEntity.ok(ApiResponse.success(response));
    }
}
