package com.ssafy.roomit.controller;

import com.ssafy.roomit.common.ApiResponse;
import com.ssafy.roomit.common.PageResponse;
import com.ssafy.roomit.config.ApiErrors;
import com.ssafy.roomit.config.JwtAuth;
import com.ssafy.roomit.dto.request.WishRequest;
import com.ssafy.roomit.dto.response.WishResponse;
import com.ssafy.roomit.service.WishService;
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
@RequestMapping("/wishes")
@RequiredArgsConstructor
@SecurityRequirement(name = "bearerAuth")
@Tag(name = "관심상품", description = "관심상품 등록·조회·해제 API (F17). Authorization: Bearer {JWT} 필요")
public class WishController {

    private final WishService wishService;
    private final JwtAuth jwtAuth;

    @GetMapping
    @Operation(summary = "내 관심상품 목록", description = "sort는 createdAt(등록순), price, name 중 하나와 asc/desc. 기본 createdAt,desc")
    public ResponseEntity<ApiResponse<PageResponse<WishResponse>>> getWishes(
            @Parameter(hidden = true) @RequestHeader(value = "Authorization", required = false) String authorization,
            @Parameter(description = "페이지(1부터)", example = "1") @RequestParam(defaultValue = "1") int page,
            @Parameter(description = "페이지 크기(1~100)", example = "20") @RequestParam(defaultValue = "20") int size,
            @Parameter(description = "정렬", example = "createdAt,desc") @RequestParam(defaultValue = "createdAt,desc") String sort) {
        Long userId = jwtAuth.requireUserId(authorization);
        return ResponseEntity.ok(ApiResponse.success(wishService.getWishes(userId, page, size, sort)));
    }

    @PostMapping
    @Operation(summary = "관심상품 등록", description = "새로 등록하면 201, 이미 등록된 상품이면 200과 기존 내용을 돌려줍니다")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "201", description = "새로 등록함", useReturnTypeSchema = true)
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "이미 등록되어 있음", useReturnTypeSchema = true)
    @ApiErrors(404)
    public ResponseEntity<ApiResponse<WishResponse>> addWish(
            @Parameter(hidden = true) @RequestHeader(value = "Authorization", required = false) String authorization,
            @Valid @RequestBody WishRequest request) {
        Long userId = jwtAuth.requireUserId(authorization);
        WishService.Result result = wishService.addWish(userId, request.getProductId());
        return result.created()
                ? ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.created(result.wish()))
                : ResponseEntity.ok(ApiResponse.success(result.wish()));
    }

    @DeleteMapping("/{productId}")
    @Operation(summary = "관심상품 해제", description = "성공하면 204(본문 없음), 등록되지 않은 상품이면 404")
    @ApiErrors(404)
    public ResponseEntity<Void> removeWish(
            @Parameter(hidden = true) @RequestHeader(value = "Authorization", required = false) String authorization,
            @Parameter(description = "상품 ID", example = "1") @PathVariable Long productId) {
        Long userId = jwtAuth.requireUserId(authorization);
        wishService.removeWish(userId, productId);
        return ResponseEntity.noContent().build();
    }
}
