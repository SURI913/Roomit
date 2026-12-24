package com.ssafy.roomit.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.time.LocalDateTime;

@Getter
@AllArgsConstructor
@Schema(description = "상품 후기")
public class ReviewResponse {
    @Schema(example = "1") private Long reviewId;
    @Schema(example = "1") private Long productId;
    @Schema(description = "작성자 ID. 로그인한 사용자의 userId와 같으면 내 후기(수정 버튼 표시용)", example = "1") private Long userId;
    @Schema(example = "테스트유저") private String userName;
    @Schema(description = "별점 (1~5)", example = "5") private Integer rating;
    @Schema(example = "색감이 사진과 같고 튼튼해요") private String content;
    @Schema(description = "작성 시각 (ISO 8601)") private LocalDateTime createdAt;
    @Schema(description = "마지막 수정 시각. 수정한 적이 없으면 createdAt과 같음") private LocalDateTime updatedAt;
}
