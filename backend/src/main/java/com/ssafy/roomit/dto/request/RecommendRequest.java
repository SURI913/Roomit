package com.ssafy.roomit.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.Getter;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@Schema(description = "AI 인테리어 추천 요청")
public class RecommendRequest {

    @Schema(description = "방 종류", example = "원룸")
    private String roomType;

    @Schema(description = "방 크기", example = "6평")
    private String roomSize;

    @Schema(description = "사용자가 고른 스타일 태그", example = "[\"미니멀\", \"내추럴\"]")
    private List<String> styleTags = new ArrayList<>();

    @Schema(description = "앱의 온디바이스 모델(EfficientNet-Lite0)이 방 사진에서 찾은 라벨 상위 몇 개 (영문 그대로)",
            example = "[\"studio couch\", \"desk\", \"table lamp\"]")
    private List<String> detectedLabels = new ArrayList<>();

    @Schema(description = "필요한 가구 (카테고리 이름). 보내면 그 종류만 추천하고, 비우면 자유롭게 추천합니다", example = "[\"책상\", \"조명\"]")
    private List<String> furnitureNeeds = new ArrayList<>();

    @Schema(description = "예산 최소 (원)", example = "0")
    private Long budgetMin;

    @Schema(description = "예산 최대 (원). 추천 상품 가격 합이 아니라 상품 1개 기준 상한. 0이거나 없으면 제한 없음", example = "500000")
    private Long budgetMax;

    @Schema(description = "추천 받을 상품 개수 (1~10, 기본 5)", example = "5", defaultValue = "5")
    @Min(1) @Max(10)
    private int count = 5;
}
