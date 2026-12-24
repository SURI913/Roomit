package com.ssafy.roomit.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
@Schema(description = "재고 변경 결과")
public class InventoryResponse {
    @Schema(example = "2") private Long storeId;
    @Schema(example = "1") private Long productId;
    @Schema(example = "1") private int quantity;
    @Schema(description = "IN_STOCK / LOW_STOCK / OUT_OF_STOCK", example = "LOW_STOCK") private String stockStatus;
    @Schema(description = "이번 변경으로 재고 부족 알림을 보낸 사용자 수 (이미 보낸 상태면 0)", example = "1") private int notifiedUsers;
}
