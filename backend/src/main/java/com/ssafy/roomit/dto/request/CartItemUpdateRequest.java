package com.ssafy.roomit.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter @Setter @NoArgsConstructor
@Schema(description = "장바구니 수량 변경 요청")
public class CartItemUpdateRequest {
    @NotNull(message = "quantity는 필수입니다")
    @Min(value = 1, message = "수량은 1 이상이어야 합니다")
    @Schema(description = "바꿀 수량 (1 이상)", example = "3")
    private Integer quantity;
}
