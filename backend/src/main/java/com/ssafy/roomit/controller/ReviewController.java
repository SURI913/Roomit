package com.ssafy.roomit.controller;

import com.ssafy.roomit.common.ApiResponse;
import com.ssafy.roomit.common.PageResponse;
import com.ssafy.roomit.config.ApiErrors;
import com.ssafy.roomit.config.JwtAuth;
import com.ssafy.roomit.dto.request.ReviewRequest;
import com.ssafy.roomit.dto.response.ReviewResponse;
import com.ssafy.roomit.service.ReviewService;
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
@RequestMapping("/products/{productId}/reviews")
@RequiredArgsConstructor
@Tag(name = "후기", description = "상품 후기·별점 API. 작성·수정·삭제는 Authorization: Bearer {JWT} 필요")
public class ReviewController {

    private final ReviewService reviewService;
    private final JwtAuth jwtAuth;

    @GetMapping
    @Operation(summary = "상품 후기 목록", description = "로그인 없이 볼 수 있습니다. sort: createdAt, rating + asc/desc. 기본 createdAt,desc")
    @ApiErrors(404)
    public ResponseEntity<ApiResponse<PageResponse<ReviewResponse>>> getReviews(
            @Parameter(description = "상품 ID", example = "1") @PathVariable Long productId,
            @Parameter(description = "페이지(1부터)", example = "1") @RequestParam(defaultValue = "1") int page,
            @Parameter(description = "페이지 크기(1~100)", example = "20") @RequestParam(defaultValue = "20") int size,
            @Parameter(description = "정렬", example = "createdAt,desc") @RequestParam(defaultValue = "createdAt,desc") String sort) {
        return ResponseEntity.ok(ApiResponse.success(reviewService.getReviews(productId, page, size, sort)));
    }

    @PostMapping
    @SecurityRequirement(name = "bearerAuth")
    @Operation(summary = "후기 작성", description = "성공하면 201. 한 상품에 후기는 1개만 쓸 수 있고, 이미 썼으면 400")
    @ResponseStatus(HttpStatus.CREATED)
    @ApiErrors(404)
    public ResponseEntity<ApiResponse<ReviewResponse>> addReview(
            @Parameter(hidden = true) @RequestHeader(value = "Authorization", required = false) String authorization,
            @Parameter(description = "상품 ID", example = "1") @PathVariable Long productId,
            @Valid @RequestBody ReviewRequest request) {
        Long userId = jwtAuth.requireUserId(authorization);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.created(reviewService.addReview(userId, productId, request)));
    }

    @PutMapping("/{reviewId}")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(summary = "후기 수정", description = "작성자만 수정할 수 있습니다. 다른 사람의 후기면 403, 없는 후기면 404")
    @ApiErrors({403, 404})
    public ResponseEntity<ApiResponse<ReviewResponse>> updateReview(
            @Parameter(hidden = true) @RequestHeader(value = "Authorization", required = false) String authorization,
            @Parameter(description = "상품 ID", example = "1") @PathVariable Long productId,
            @Parameter(description = "후기 ID", example = "1") @PathVariable Long reviewId,
            @Valid @RequestBody ReviewRequest request) {
        Long userId = jwtAuth.requireUserId(authorization);
        return ResponseEntity.ok(ApiResponse.success(reviewService.updateReview(userId, productId, reviewId, request)));
    }

    @DeleteMapping("/{reviewId}")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(summary = "후기 삭제", description = "작성자만 삭제할 수 있습니다. 성공하면 204(본문 없음), 다른 사람의 후기면 403, 없는 후기면 404")
    @ApiErrors({403, 404})
    public ResponseEntity<Void> deleteReview(
            @Parameter(hidden = true) @RequestHeader(value = "Authorization", required = false) String authorization,
            @Parameter(description = "상품 ID", example = "1") @PathVariable Long productId,
            @Parameter(description = "후기 ID", example = "1") @PathVariable Long reviewId) {
        Long userId = jwtAuth.requireUserId(authorization);
        reviewService.deleteReview(userId, productId, reviewId);
        return ResponseEntity.noContent().build();
    }
}
