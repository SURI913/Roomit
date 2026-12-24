package com.ssafy.roomit.controller;

import com.ssafy.roomit.common.ApiResponse;
import com.ssafy.roomit.config.ApiErrors;
import com.ssafy.roomit.config.JwtAuth;
import com.ssafy.roomit.dto.request.InventoryUpdateRequest;
import com.ssafy.roomit.dto.response.InventoryResponse;
import com.ssafy.roomit.service.InventoryService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/stores/{storeId}/inventories/{productId}")
@RequiredArgsConstructor
@SecurityRequirement(name = "bearerAuth")
@Tag(name = "매장", description = "가까운 매장·거리·매장별 재고 조회(F16), 재고 변경(F17) API")
public class InventoryController {

    private final InventoryService inventoryService;
    private final JwtAuth jwtAuth;

    @PutMapping
    @Operation(summary = "매장 재고 수량 변경",
            description = "재고가 2개 이하로 내려가면 이 상품을 관심상품으로 등록한 사용자에게 FCM 알림을 한 번 보냅니다(중복 방지). "
                    + "재고가 다시 3개 이상이 되면 다음 부족 때 다시 알립니다. 픽업 주문으로 줄어들 때도 같습니다. 시연용 관리 API입니다.")
    @ApiErrors(404)
    public ResponseEntity<ApiResponse<InventoryResponse>> updateQuantity(
            @Parameter(hidden = true) @RequestHeader(value = "Authorization", required = false) String authorization,
            @Parameter(description = "매장 ID", example = "2") @PathVariable Long storeId,
            @Parameter(description = "상품 ID", example = "1") @PathVariable Long productId,
            @Valid @RequestBody InventoryUpdateRequest request) {
        jwtAuth.requireUserId(authorization);
        return ResponseEntity.ok(ApiResponse.success(
                inventoryService.updateQuantity(storeId, productId, request.getQuantity())));
    }
}
