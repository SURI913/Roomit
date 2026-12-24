package com.ssafy.roomit.controller;

import com.ssafy.roomit.common.ApiResponse;
import com.ssafy.roomit.common.PageResponse;
import com.ssafy.roomit.config.ApiErrors;
import com.ssafy.roomit.dto.response.StoreResponse;
import com.ssafy.roomit.service.StoreService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/stores")
@RequiredArgsConstructor
@Tag(name = "매장", description = "가까운 매장·거리·매장별 재고 조회(F16), 재고 변경(F17) API")
public class StoreController {

    private final StoreService storeService;

    @GetMapping
    @Operation(summary = "가까운 매장 조회",
            description = "lat, lng를 보내면 가까운 순으로 정렬하고 거리(km)를 계산합니다. "
                    + "productId를 보내면 그 상품을 전시하는 매장만, 매장별 재고 수량과 상태와 함께 돌려줍니다.")
    @ApiErrors(404)
    public ResponseEntity<ApiResponse<PageResponse<StoreResponse>>> getStores(
            @Parameter(description = "사용자 위도", example = "37.2") @RequestParam(required = false) Double lat,
            @Parameter(description = "사용자 경도", example = "127.0") @RequestParam(required = false) Double lng,
            @Parameter(description = "이 거리(km) 안의 매장만. 생략하면 제한 없음", example = "50") @RequestParam(required = false) Double radiusKm,
            @Parameter(description = "재고를 확인할 상품 ID", example = "1") @RequestParam(required = false) Long productId,
            @Parameter(description = "페이지(1부터)", example = "1") @RequestParam(defaultValue = "1") int page,
            @Parameter(description = "페이지 크기(1~100)", example = "20") @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(ApiResponse.success(storeService.findStores(lat, lng, radiusKm, productId, page, size)));
    }

    @GetMapping("/{storeId}")
    @Operation(summary = "매장 상세 조회",
            description = "lat, lng를 보내면 거리, productId를 보내면 이 매장의 그 상품 재고를 함께 돌려줍니다.")
    @ApiErrors(404)
    public ResponseEntity<ApiResponse<StoreResponse>> getStore(
            @Parameter(description = "매장 ID", example = "2") @PathVariable Long storeId,
            @Parameter(description = "사용자 위도. lng와 함께 보냅니다", example = "37.2") @RequestParam(required = false) Double lat,
            @Parameter(description = "사용자 경도", example = "127.0") @RequestParam(required = false) Double lng,
            @Parameter(description = "재고를 확인할 상품 ID", example = "1") @RequestParam(required = false) Long productId) {
        return ResponseEntity.ok(ApiResponse.success(storeService.getStore(storeId, lat, lng, productId)));
    }
}
