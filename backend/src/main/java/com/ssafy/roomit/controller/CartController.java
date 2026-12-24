package com.ssafy.roomit.controller;

import com.ssafy.roomit.common.ApiResponse;
import com.ssafy.roomit.config.ApiErrors;
import com.ssafy.roomit.config.JwtAuth;
import com.ssafy.roomit.dto.request.CartItemRequest;
import com.ssafy.roomit.dto.request.CartItemUpdateRequest;
import com.ssafy.roomit.dto.response.CartResponse;
import com.ssafy.roomit.service.CartService;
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
@RequestMapping("/cart")
@RequiredArgsConstructor
@SecurityRequirement(name = "bearerAuth")
@Tag(name = "장바구니", description = "장바구니 조회·추가·수량 변경·삭제 API. Authorization: Bearer {JWT} 필요")
public class CartController {

    private final CartService cartService;
    private final JwtAuth jwtAuth;

    @GetMapping
    @Operation(summary = "내 장바구니 조회")
    public ResponseEntity<ApiResponse<CartResponse>> getCart(
            @Parameter(hidden = true) @RequestHeader(value = "Authorization", required = false) String authorization) {
        Long userId = jwtAuth.requireUserId(authorization);
        return ResponseEntity.ok(ApiResponse.success(cartService.getCart(userId)));
    }

    @PostMapping("/items")
    @Operation(summary = "장바구니에 상품 추가", description = "성공하면 201. 이미 담긴 상품이면 수량이 더해집니다")
    @ResponseStatus(HttpStatus.CREATED)
    @ApiErrors(404)
    public ResponseEntity<ApiResponse<CartResponse>> addItem(
            @Parameter(hidden = true) @RequestHeader(value = "Authorization", required = false) String authorization,
            @Valid @RequestBody CartItemRequest request) {
        Long userId = jwtAuth.requireUserId(authorization);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.created(cartService.addItem(userId, request)));
    }

    @PutMapping("/items/{cartItemId}")
    @Operation(summary = "장바구니 수량 변경")
    @ApiErrors(404)
    public ResponseEntity<ApiResponse<CartResponse>> updateQuantity(
            @Parameter(hidden = true) @RequestHeader(value = "Authorization", required = false) String authorization,
            @Parameter(description = "장바구니 항목 ID", example = "1") @PathVariable Long cartItemId,
            @Valid @RequestBody CartItemUpdateRequest request) {
        Long userId = jwtAuth.requireUserId(authorization);
        return ResponseEntity.ok(ApiResponse.success(cartService.updateQuantity(userId, cartItemId, request.getQuantity())));
    }

    @DeleteMapping("/items/{cartItemId}")
    @Operation(summary = "장바구니 항목 삭제", description = "성공하면 204(본문 없음), 내 장바구니에 없는 항목이면 404")
    @ApiErrors(404)
    public ResponseEntity<Void> removeItem(
            @Parameter(hidden = true) @RequestHeader(value = "Authorization", required = false) String authorization,
            @Parameter(description = "장바구니 항목 ID", example = "1") @PathVariable Long cartItemId) {
        Long userId = jwtAuth.requireUserId(authorization);
        cartService.removeItem(userId, cartItemId);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping
    @Operation(summary = "장바구니 비우기", description = "성공하면 204(본문 없음)")
    public ResponseEntity<Void> clearCart(
            @Parameter(hidden = true) @RequestHeader(value = "Authorization", required = false) String authorization) {
        Long userId = jwtAuth.requireUserId(authorization);
        cartService.clearCart(userId);
        return ResponseEntity.noContent().build();
    }
}
