package com.ssafy.roomit.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.List;

@Getter
@AllArgsConstructor
@Schema(description = "AI 인테리어 추천 결과")
public class RecommendResponse {

    @Schema(description = "추천 전체 설명. 필요한 가구가 예산 안에 없으면 그 안내 문구가 앞에 붙습니다", example = "원목 톤의 미니멀한 원룸에 맞춰 작업 공간을 먼저 채우는 구성을 추천합니다.")
    private String summary;

    @Schema(description = "추천 상품 목록. 모두 DB에 실제로 있는 상품입니다. 맞는 상품이 없으면 빈 배열")
    private List<Item> items;

    @Schema(description = "결과 출처: OPENAI 또는 GEMINI(생성형 AI, 현재 설정은 OPENAI), FALLBACK(키가 없거나 AI 호출 실패, 또는 예산 안에 맞는 상품이 없을 때 규칙 기반)", example = "OPENAI")
    private String source;

    @Getter
    @AllArgsConstructor
    @Schema(description = "추천 상품")
    public static class Item {
        @Schema(example = "19") private Long productId;
        @Schema(example = "심플 원목 책상") private String name;
        @Schema(example = "책상") private String category;
        @Schema(example = "189000") private Long price;
        @Schema(example = "/images/products/19.png") private String imageUrl;
        @Schema(description = "추천 이유", example = "원목 소재가 선택한 스타일과 맞고 1200 폭이라 원룸에 부담이 없습니다.")
        private String reason;
    }
}
