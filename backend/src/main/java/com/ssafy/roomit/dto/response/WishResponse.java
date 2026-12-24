package com.ssafy.roomit.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
@Schema(description = "관심상품")
public class WishResponse {
    @Schema(example = "1") private Long productId;
    @Schema(example = "3인 패브릭 소파") private String name;
    @Schema(example = "3인 소파") private String categoryName;
    @Schema(example = "590000") private Long price;
    @Schema(description = "대표 이미지 주소. /로 시작하면 서버 주소를 앞에 붙입니다", example = "/images/products/1.png") private String imageUrl;
    @Schema(example = "true") private Boolean arSupported;
}
