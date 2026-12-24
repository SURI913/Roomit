package com.ssafy.roomit.service;

import com.ssafy.roomit.dto.response.ProductListResponse;
import com.ssafy.roomit.dto.response.ProductResponse;
import com.ssafy.roomit.entity.Product;
import com.ssafy.roomit.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ProductService {

    private final ProductRepository productRepository;
    private final CategoryService categoryService;
    private final ReviewService reviewService;

    public List<ProductListResponse> getAllProducts() {
        return withRatings(productRepository.findAll());
    }

    // 대분류·중분류 ID를 주면 그 아래 소분류 상품까지 모두 반환 ("전체 보기")
    public List<ProductListResponse> getProductsByCategory(Long categoryId) {
        List<Long> categoryIds = categoryService.getSelfAndDescendantIds(categoryId);
        return withRatings(productRepository.findByCategoryCategoryIdIn(categoryIds));
    }

    public ProductResponse getProductById(Long productId) {
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new NoSuchElementException("상품을 찾을 수 없습니다"));
        return ProductResponse.from(product, reviewService.getRatingSummary(productId));
    }

    // AR 배치용 3D 모델(.glb). 파일은 resources/static/ 아래 modelAssetUrl 경로에 둡니다
    public Resource getProductModel(Long productId) {
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new NoSuchElementException("상품을 찾을 수 없습니다"));
        String path = product.getModelAssetUrl();
        if (!Boolean.TRUE.equals(product.getArSupported()) || path == null || !path.matches("models/[\\w-]+\\.glb")) {
            throw new NoSuchElementException("AR 모델이 없는 상품입니다");
        }
        Resource model = new ClassPathResource("static/" + path);
        if (!model.exists()) {
            throw new NoSuchElementException("AR 모델 파일을 찾을 수 없습니다");
        }
        return model;
    }

    public List<ProductListResponse> searchProducts(String keyword) {
        return withRatings(productRepository.searchByName(keyword));
    }

    // 후기 개수·평균 별점은 한 번에 조회해서 상품마다 붙입니다
    private List<ProductListResponse> withRatings(List<Product> products) {
        Map<Long, ReviewService.RatingSummary> ratings = reviewService.getRatingSummaries();
        return products.stream()
                .map(p -> ProductListResponse.from(p,
                        ratings.getOrDefault(p.getProductId(), ReviewService.RatingSummary.NONE)))
                .toList();
    }
}
