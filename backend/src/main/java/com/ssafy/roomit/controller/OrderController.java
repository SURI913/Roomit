package com.ssafy.roomit.controller;

import com.ssafy.roomit.common.ApiResponse;
import com.ssafy.roomit.common.PageResponse;
import com.ssafy.roomit.common.SortSpec;
import com.ssafy.roomit.config.ApiErrors;
import com.ssafy.roomit.config.JwtAuth;
import com.ssafy.roomit.dto.request.OrderRequest;
import com.ssafy.roomit.dto.response.OrderListResponse;
import com.ssafy.roomit.dto.response.OrderResponse;
import com.ssafy.roomit.service.OrderService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Comparator;

@Tag(name = "주문", description = "주문 API. Authorization: Bearer {JWT} 필요")
@RestController
@RequestMapping("/orders")
@RequiredArgsConstructor
@SecurityRequirement(name = "bearerAuth")
public class OrderController {

    private final OrderService orderService;
    private final JwtAuth jwtAuth;

    @Operation(summary = "주문 생성", description = "내 장바구니에 담긴 상품 전체를 주문하고 장바구니를 비웁니다. 성공하면 201, 장바구니가 비어 있으면 400. "
            + "픽업 주문이면 그 매장 재고가 주문 수량만큼 줄고(최소 0), 2개 이하가 되면 관심상품 알림을 보냅니다. 배송 주문은 재고를 바꾸지 않습니다")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @ApiErrors(404)
    public ResponseEntity<ApiResponse<OrderResponse>> createOrder(
            @Parameter(hidden = true) @RequestHeader(value = "Authorization", required = false) String authorization,
            @Valid @RequestBody OrderRequest request) {
        Long userId = jwtAuth.requireUserId(authorization);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.created(orderService.createOrder(userId, request)));
    }

    @Operation(summary = "내 주문 목록 조회", description = "최근 months개월 동안의 주문만 조회합니다. months는 1~60, 기본 3. "
            + "sort: createdAt(주문 시각), totalAmount + asc/desc. 기본 createdAt,desc")
    @GetMapping
    public ResponseEntity<ApiResponse<PageResponse<OrderListResponse>>> getOrders(
            @Parameter(hidden = true) @RequestHeader(value = "Authorization", required = false) String authorization,
            @Parameter(description = "조회 기간(개월, 1~60)", example = "3") @RequestParam(defaultValue = "3") int months,
            @Parameter(description = "페이지(1부터)", example = "1") @RequestParam(defaultValue = "1") int page,
            @Parameter(description = "페이지 크기(1~100)", example = "20") @RequestParam(defaultValue = "20") int size,
            @Parameter(description = "정렬", example = "createdAt,desc") @RequestParam(defaultValue = "createdAt,desc") String sort) {
        Long userId = jwtAuth.requireUserId(authorization);
        Map<String, Comparator<OrderListResponse>> fields = new LinkedHashMap<>();
        fields.put("createdAt", SortSpec.by(OrderListResponse::getOrderedAt));
        fields.put("totalAmount", SortSpec.by(OrderListResponse::getTotalAmount));
        var sorted = SortSpec.apply(orderService.getOrders(userId, months), sort, "createdAt,desc", fields);
        return ResponseEntity.ok(ApiResponse.success(PageResponse.of(sorted, page, size)));
    }

    @Operation(summary = "주문 상세 조회", description = "내 주문이 아니면 404를 돌려줍니다")
    @GetMapping("/{orderId}")
    @ApiErrors(404)
    public ResponseEntity<ApiResponse<OrderResponse>> getOrderById(
            @Parameter(hidden = true) @RequestHeader(value = "Authorization", required = false) String authorization,
            @Parameter(description = "주문 ID", example = "1") @PathVariable Long orderId) {
        Long userId = jwtAuth.requireUserId(authorization);
        return ResponseEntity.ok(ApiResponse.success(orderService.getOrderById(userId, orderId)));
    }
}
