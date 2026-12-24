package com.ssafy.roomit.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter @Setter @NoArgsConstructor
@Schema(description = "재고 변경 요청")
public class InventoryUpdateRequest {
    @NotNull(message = "quantity는 필수입니다")
    @Min(value = 0, message = "quantity는 0 이상이어야 합니다")
    @Schema(description = "변경할 재고 수량", example = "1")
    private Integer quantity;
}
