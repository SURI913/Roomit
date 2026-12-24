package com.ssafy.roomit.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Schema(description = "장바구니 담기 요청")
public class CartItemRequest {

    @Schema(description = "담을 상품 ID", example = "1")
    @NotNull(message = "상품 ID는 필수입니다")
    private Long productId;

    @Schema(description = "수량 (1 이상, 기본값 1). 이미 담긴 상품이면 수량이 더해집니다", example = "2", defaultValue = "1")
    @Min(value = 1, message = "수량은 1 이상이어야 합니다")
    private int quantity = 1;
}
