package com.ssafy.roomit.dto.response;

import com.ssafy.roomit.entity.Cart;
import com.ssafy.roomit.entity.CartItem;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.List;

@Getter
@AllArgsConstructor
@Schema(description = "장바구니")
public class CartResponse {
    @Schema(description = "장바구니 ID", example = "1")
    private Long cartId;
    @Schema(description = "담긴 상품 목록. 비어 있으면 빈 배열")
    private List<CartItemResponse> items;
    @Schema(description = "합계 금액(원)", example = "298000")
    private Long totalPrice;

    public static CartResponse from(Cart cart) {
        List<CartItemResponse> items = cart.getItems().stream()
                .map(CartItemResponse::from)
                .toList();

        long total = items.stream()
                .mapToLong(CartItemResponse::getSubtotal)
                .sum();

        return new CartResponse(cart.getCartId(), items, total);
    }

    @Getter
    @AllArgsConstructor
    @Schema(description = "장바구니 항목")
    public static class CartItemResponse {
        @Schema(description = "장바구니 항목 ID. 수량 변경·삭제에 씁니다", example = "1")
        private Long cartItemId;
        @Schema(description = "상품 ID", example = "1")
        private Long productId;
        @Schema(description = "상품명", example = "5단 와이드 서랍장")
        private String productName;
        @Schema(description = "현재 상품 가격(원)", example = "149000")
        private Long price;
        @Schema(description = "대표 이미지 주소. /로 시작하면 서버 주소를 앞에 붙입니다", example = "/images/products/1.png")
        private String imageUrl;
        @Schema(description = "수량", example = "2")
        private int quantity;
        @Schema(description = "가격 × 수량(원)", example = "298000")
        private Long subtotal;

        public static CartItemResponse from(CartItem item) {
            long subtotal = item.getProduct().getPrice() * item.getQuantity();
            return new CartItemResponse(
                    item.getCartItemId(),
                    item.getProduct().getProductId(),
                    item.getProduct().getName(),
                    item.getProduct().getPrice(),
                    item.getProduct().getImageUrl(),
                    item.getQuantity(),
                    subtotal
            );
        }
    }
}
