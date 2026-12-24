package com.ssafy.roomit.dto.response;

import com.ssafy.roomit.entity.Product;
import com.ssafy.roomit.entity.ProductImage;
import com.ssafy.roomit.service.ReviewService.RatingSummary;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.List;

@Getter
@AllArgsConstructor
@Schema(description = "상품 상세")
public class ProductResponse {
    @Schema(description = "상품 ID", example = "1")
    private Long id;
    @Schema(description = "상품명", example = "5단 와이드 서랍장")
    private String name;
    @Schema(description = "소분류 카테고리 ID", example = "100")
    private Long categoryId;
    @Schema(description = "소분류 카테고리 이름", example = "서랍장")
    private String categoryName;
    @Schema(description = "상품 설명", example = "넉넉한 5단 수납 서랍장입니다.")
    private String description;
    @Schema(description = "가격(원)", example = "149000")
    private Long price;
    @Schema(description = "무게(kg). 없으면 null", example = "28.0")
    private BigDecimal weight;
    @Schema(description = "가로(cm)", example = "80.0")
    private BigDecimal width;
    @Schema(description = "높이(cm)", example = "110.0")
    private BigDecimal height;
    @Schema(description = "깊이(cm)", example = "40.0")
    private BigDecimal depth;
    @Schema(description = "크기 표기", example = "80x40x110")
    private String dimensions;
    @Schema(description = "색상", example = "화이트")
    private String color;
    @Schema(description = "대표 이미지 주소. /로 시작하면 서버 주소를 앞에 붙입니다", example = "/images/products/1.png")
    private String imageUrl;
    @Schema(description = "3D 모델 경로. 없으면 null. 파일은 GET /products/{productId}/model로 받습니다", example = "models/mid_century_lounge_chair.glb")
    private String modelAssetUrl;
    @Schema(description = "AR 배치 지원 여부", example = "true")
    private Boolean arSupported;
    @Schema(description = "추가 이미지 주소 목록(정렬 순서대로). 없으면 빈 배열")
    private List<String> imageUrls;
    @Schema(description = "후기 개수", example = "3")
    private Integer reviewCount;
    @Schema(description = "평균 별점(소수 첫째 자리), 후기가 없으면 0.0", example = "4.3")
    private Double averageRating;

    public static ProductResponse from(Product product, RatingSummary rating) {
        List<String> imageUrls = product.getImages().stream()
                .sorted(Comparator.comparing(ProductImage::getSortOrder))
                .map(ProductImage::getImageUrl)
                .toList();

        return new ProductResponse(
                product.getProductId(),
                product.getName(),
                product.getCategory() != null ? product.getCategory().getCategoryId() : null,
                product.getCategory() != null ? product.getCategory().getName() : null,
                product.getDescription(),
                product.getPrice(),
                product.getWeight(),
                product.getWidth(),
                product.getHeight(),
                product.getDepth(),
                product.getDimensions(),
                product.getColor(),
                product.getImageUrl(),
                product.getModelAssetUrl(),
                product.getArSupported(),
                imageUrls,
                rating.reviewCount(),
                rating.averageRating()
        );
    }
}
