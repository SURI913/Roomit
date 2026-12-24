package com.ssafy.roomit.dto.response;

import com.ssafy.roomit.entity.Product;
import com.ssafy.roomit.service.ReviewService.RatingSummary;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.math.BigDecimal;

@Getter
@AllArgsConstructor
@Schema(description = "상품 목록 항목")
public class ProductListResponse {
    @Schema(description = "상품 ID", example = "1")
    private Long id;
    @Schema(description = "상품명", example = "5단 와이드 서랍장")
    private String name;
    @Schema(description = "소분류 카테고리 ID", example = "100")
    private Long categoryId;
    @Schema(description = "소분류 카테고리 이름", example = "서랍장")
    private String categoryName;
    @Schema(description = "가격(원)", example = "149000")
    private Long price;
    @Schema(description = "가로(cm)", example = "80.0")
    private BigDecimal width;
    @Schema(description = "깊이(cm)", example = "40.0")
    private BigDecimal depth;
    @Schema(description = "높이(cm)", example = "110.0")
    private BigDecimal height;
    @Schema(description = "대표 이미지 주소. /로 시작하면 서버 주소를 앞에 붙입니다", example = "/images/products/1.png")
    private String imageUrl;
    @Schema(description = "3D 모델 경로. 없으면 null. 파일은 GET /products/{productId}/model로 받습니다", example = "models/mid_century_lounge_chair.glb")
    private String modelAssetUrl;
    @Schema(description = "AR 배치 지원 여부", example = "true")
    private Boolean arSupported;
    @Schema(description = "후기 개수", example = "3")
    private Integer reviewCount;
    @Schema(description = "평균 별점(소수 첫째 자리), 후기가 없으면 0.0", example = "4.3")
    private Double averageRating;

    public static ProductListResponse from(Product product, RatingSummary rating) {
        return new ProductListResponse(
                product.getProductId(),
                product.getName(),
                product.getCategory() != null ? product.getCategory().getCategoryId() : null,
                product.getCategory() != null ? product.getCategory().getName() : null,
                product.getPrice(),
                product.getWidth(),
                product.getDepth(),
                product.getHeight(),
                product.getImageUrl(),
                product.getModelAssetUrl(),
                product.getArSupported(),
                rating.reviewCount(),
                rating.averageRating()
        );
    }
}
