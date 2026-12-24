package com.ssafy.roomit.controller;

import com.ssafy.roomit.common.ApiResponse;
import com.ssafy.roomit.common.PageResponse;
import com.ssafy.roomit.common.SortSpec;
import com.ssafy.roomit.config.ApiErrors;
import com.ssafy.roomit.dto.response.ProductListResponse;
import com.ssafy.roomit.dto.response.ProductResponse;
import com.ssafy.roomit.service.ProductService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/products")
@RequiredArgsConstructor
@Tag(name = "상품", description = "상품 목록·상세·검색 API")
public class ProductController {

    private static final Map<String, Comparator<ProductListResponse>> SORT_FIELDS = new LinkedHashMap<>();
    static {
        SORT_FIELDS.put("id", SortSpec.by(ProductListResponse::getId));
        SORT_FIELDS.put("price", SortSpec.by(ProductListResponse::getPrice));
        SORT_FIELDS.put("name", SortSpec.by(ProductListResponse::getName));
    }

    private static final MediaType GLB = MediaType.parseMediaType("model/gltf-binary");

    private final ProductService productService;

    @GetMapping
    @Operation(summary = "상품 목록 조회",
            description = "categoryId 없이 부르면 전체 상품. 대분류·중분류 ID를 주면 그 아래 소분류 상품까지 모두 반환합니다(전체 보기). "
                    + "sort: id, price, name + asc/desc (기본 id,asc)")
    public ResponseEntity<ApiResponse<PageResponse<ProductListResponse>>> getProducts(
            @Parameter(description = "카테고리 ID (대·중·소분류 모두 가능)", example = "11")
            @RequestParam(required = false) Long categoryId,
            @Parameter(description = "페이지(1부터)", example = "1") @RequestParam(defaultValue = "1") int page,
            @Parameter(description = "페이지 크기(1~100)", example = "20") @RequestParam(defaultValue = "20") int size,
            @Parameter(description = "정렬", example = "price,asc") @RequestParam(required = false) String sort) {
        List<ProductListResponse> products = categoryId != null
                ? productService.getProductsByCategory(categoryId)
                : productService.getAllProducts();
        return ResponseEntity.ok(ApiResponse.success(page(products, page, size, sort)));
    }

    @GetMapping("/{productId}")
    @Operation(summary = "상품 상세 조회")
    @ApiErrors(404)
    public ResponseEntity<ApiResponse<ProductResponse>> getProduct(@Parameter(description = "상품 ID", example = "1") @PathVariable Long productId) {
        return ResponseEntity.ok(ApiResponse.success(productService.getProductById(productId)));
    }

    @GetMapping("/{productId}/model")
    @Operation(summary = "상품 3D 모델 조회 (AR 배치용)",
            description = "arSupported가 true인 상품의 .glb 파일을 그대로 내려줍니다. 모델이 없으면 404")
    @ApiErrors(404)
    public ResponseEntity<Resource> getProductModel(@Parameter(description = "상품 ID", example = "1") @PathVariable Long productId) {
        Resource model = productService.getProductModel(productId);
        // 브라우저에서 받을 때 주소의 'model' 대신 실제 파일 이름으로 저장되게 합니다
        ContentDisposition fileName = ContentDisposition.inline().filename(model.getFilename()).build();
        return ResponseEntity.ok()
                .contentType(GLB)
                .header(HttpHeaders.CONTENT_DISPOSITION, fileName.toString())
                .body(model);
    }

    @GetMapping("/search")
    @Operation(summary = "상품 검색", description = "q: 상품명 검색어. sort: id, price, name + asc/desc")
    public ResponseEntity<ApiResponse<PageResponse<ProductListResponse>>> searchProducts(
            @Parameter(description = "검색어", example = "소파") @RequestParam(required = false) String q,
            @Parameter(hidden = true) @RequestParam(required = false) String keyword,
            @Parameter(description = "페이지(1부터)", example = "1") @RequestParam(defaultValue = "1") int page,
            @Parameter(description = "페이지 크기(1~100)", example = "20") @RequestParam(defaultValue = "20") int size,
            @Parameter(description = "정렬", example = "price,asc") @RequestParam(required = false) String sort) {
        // 팀 규칙은 q. 예전 이름 keyword로 부르는 화면도 당분간 동작하도록 받아 둡니다
        String query = q != null ? q : keyword;
        if (query == null || query.isBlank()) {
            throw new IllegalArgumentException("검색어 q는 필수입니다");
        }
        return ResponseEntity.ok(ApiResponse.success(page(productService.searchProducts(query.trim()), page, size, sort)));
    }

    private static PageResponse<ProductListResponse> page(List<ProductListResponse> items, int page, int size, String sort) {
        return PageResponse.of(SortSpec.apply(items, sort, "id,asc", SORT_FIELDS), page, size);
    }
}
