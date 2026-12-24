package com.ssafy.roomit.dto.response;

import com.ssafy.roomit.entity.CustomerOrder;
import com.ssafy.roomit.entity.OrderItem;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.time.LocalDateTime;
import java.util.List;

@Getter
@AllArgsConstructor
@Schema(description = "주문 상세")
public class OrderResponse {
    @Schema(description = "주문 ID", example = "1")
    private Long orderId;
    @Schema(description = "주문 금액(원)", example = "298000")
    private Long totalAmount;
    @Schema(description = "주문 상태. 지금은 항상 PENDING(접수)으로 만들어집니다", example = "PENDING")
    private String status;
    @Schema(description = "받는 방법: DELIVERY(배송) 또는 PICKUP(매장 픽업)", example = "DELIVERY")
    private String fulfillmentChoice;
    @Schema(description = "배송 주소. 픽업 주문이면 null일 수 있음", example = "가상시 예시로 1")
    private String deliveryAddress;
    @Schema(description = "배송 우편번호", example = "00000")
    private String deliveryZipcode;
    @Schema(description = "수령인 연락처", example = "010-0000-0000")
    private String deliveryPhone;
    @Schema(description = "픽업 매장 ID. 배송 주문이면 null")
    private Long pickupStoreId;
    @Schema(description = "픽업 매장 이름. 배송 주문이면 null")
    private String pickupStoreName;
    @Schema(description = "주문 시각 (ISO 8601)", example = "2026-12-23T15:30:00")
    private LocalDateTime orderedAt;
    @Schema(description = "주문 상품")
    private List<OrderItemResponse> items;

    public static OrderResponse from(CustomerOrder order) {
        List<OrderItemResponse> items = order.getOrderItems().stream()
                .map(OrderItemResponse::from)
                .toList();

        return new OrderResponse(
                order.getOrderId(),
                order.getTotalAmount(),
                order.getStatus().name(),
                order.getFulfillmentChoice().name(),
                order.getDeliveryAddress(),
                order.getDeliveryZipcode(),
                order.getDeliveryPhone(),
                order.getPickupStore() != null ? order.getPickupStore().getStoreId() : null,
                order.getPickupStore() != null ? order.getPickupStore().getName() : null,
                order.getOrderedAt(),
                items
        );
    }

    @Getter
    @AllArgsConstructor
    @Schema(description = "주문 상품")
    public static class OrderItemResponse {
        @Schema(description = "주문 상품 ID", example = "1")
        private Long orderItemId;
        @Schema(description = "상품 ID", example = "1")
        private Long productId;
        @Schema(description = "상품명", example = "5단 와이드 서랍장")
        private String productName;
        @Schema(description = "대표 이미지 주소. /로 시작하면 서버 주소를 앞에 붙입니다", example = "/images/products/1.png")
        private String imageUrl;
        @Schema(description = "수량", example = "2")
        private int quantity;
        @Schema(description = "주문 당시 상품 1개 가격(원)", example = "149000")
        private Long unitPrice;
        @Schema(description = "unitPrice × quantity(원)", example = "298000")
        private Long subtotal;

        public static OrderItemResponse from(OrderItem item) {
            return new OrderItemResponse(
                    item.getOrderItemId(),
                    item.getProduct().getProductId(),
                    item.getProduct().getName(),
                    item.getProduct().getImageUrl(),
                    item.getQuantity(),
                    item.getUnitPrice(),
                    item.getUnitPrice() * item.getQuantity()
            );
        }
    }
}
