package com.ssafy.roomit.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.time.LocalDateTime;
import java.util.List;

@Getter
@AllArgsConstructor
@Schema(description = "추천 이력 한 건")
public class RecommendationHistoryResponse {
    @Schema(example = "3") private Long recommendationId;
    @Schema(description = "방 종류", example = "원룸") private String roomType;
    @Schema(description = "그때 고른 방 분위기", example = "[\"미니멀\", \"내추럴\"]") private List<String> styleTags;
    @Schema(description = "추천 설명", example = "원목 톤의 미니멀한 원룸에 맞춘 구성입니다.") private String summary;
    @Schema(description = "추천된 상품 ID (추천 순서대로)", example = "[19, 13, 4]") private List<Long> productIds;
    @Schema(description = "추천 시각 (ISO 8601)", example = "2026-12-22T15:30:00") private LocalDateTime createdAt;
}
