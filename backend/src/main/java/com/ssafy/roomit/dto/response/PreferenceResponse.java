package com.ssafy.roomit.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.List;

@Getter
@AllArgsConstructor
@Schema(description = "저장된 내 취향 (마지막 추천 요청 기준)")
public class PreferenceResponse {
    @Schema(example = "1") private Long preferenceId;
    @Schema(description = "방 종류", example = "원룸") private String roomType;
    @Schema(description = "방 크기", example = "6평") private String roomSize;
    @Schema(description = "예산 최소 (원)", example = "0") private Long budgetMin;
    @Schema(description = "예산 최대 (원), 0이면 제한 없음", example = "500000") private Long budgetMax;
    @Schema(description = "사용자가 고른 방 분위기(스타일 태그)", example = "[\"미니멀\", \"내추럴\"]") private List<String> styleTags;
    @Schema(description = "필요한 가구", example = "[\"책상\", \"조명\"]") private List<String> furnitureNeeds;
}
