package com.ssafy.roomit.entity;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "product")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Product {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "product_id")
    private Long productId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "category_id", nullable = false)
    private Category category;

    @Column(name = "name", nullable = false, length = 200)
    private String name;

    @Column(name = "description", columnDefinition = "TEXT")
    private String description;

    // 원 단위
    @Column(name = "price", nullable = false)
    @Builder.Default
    private Long price = 0L;

    // 무게(kg)
    @Column(name = "weight", precision = 10, scale = 2)
    private BigDecimal weight;

    // 가로(cm)
    @Column(name = "width", precision = 10, scale = 2)
    private BigDecimal width;

    // 높이(cm)
    @Column(name = "height", precision = 10, scale = 2)
    private BigDecimal height;

    // 깊이(cm)
    @Column(name = "depth", precision = 10, scale = 2)
    private BigDecimal depth;

    // 표시용 크기 문자열 (예: 210x92x85)
    @Column(name = "dimensions", length = 100)
    private String dimensions;

    @Column(name = "color", length = 50)
    private String color;

    // 대표 이미지
    @Column(name = "image_url", length = 500)
    private String imageUrl;

    // AR용 3D 모델 주소
    @Column(name = "model_asset_url", length = 500)
    private String modelAssetUrl;

    @Column(name = "ar_supported", nullable = false)
    @Builder.Default
    private Boolean arSupported = false;

    @Builder.Default
    @OneToMany(mappedBy = "product", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<ProductImage> images = new ArrayList<>();
}
