package com.ssafy.roomit.dto.response;

import com.ssafy.roomit.entity.CustomerOrder;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.time.LocalDateTime;
import java.util.List;

@Getter
@AllArgsConstructor
@Schema(description = "주문 목록 항목")
public class OrderListResponse {
    @Schema(description = "주문 ID", example = "1")
    private Long orderId;
    @Schema(description = "주문 금액(원)", example = "298000")
    private Long totalAmount;
    @Schema(description = "주문 상태. 지금은 항상 PENDING(접수)으로 만들어집니다", example = "PENDING")
    private String status;
    @Schema(description = "받는 방법: DELIVERY(배송) 또는 PICKUP(매장 픽업)", example = "DELIVERY")
    private String fulfillmentChoice;
    @Schema(description = "주문한 상품 종류 수(수량 합계가 아님)", example = "1")
    private int itemCount;
    @Schema(description = "주문 시각 (ISO 8601)", example = "2026-12-23T15:30:00")
    private LocalDateTime orderedAt;
    @Schema(description = "주문 상품. 주문 상세의 items와 같은 형식")
    private List<OrderResponse.OrderItemResponse> items;

    public static OrderListResponse from(CustomerOrder order) {
        return new OrderListResponse(
                order.getOrderId(),
                order.getTotalAmount(),
                order.getStatus().name(),
                order.getFulfillmentChoice().name(),
                order.getOrderItems().size(),
                order.getOrderedAt(),
                order.getOrderItems().stream()
                        .map(OrderResponse.OrderItemResponse::from)
                        .toList()
        );
    }
}
