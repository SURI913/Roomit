package com.ssafy.roomit.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter @Setter @NoArgsConstructor
@Schema(description = "관심상품 등록 요청")
public class WishRequest {
    @NotNull(message = "productId는 필수입니다")
    @Schema(description = "관심 등록할 상품 ID", example = "1")
    private Long productId;
}
