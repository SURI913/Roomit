package com.ssafy.roomit.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Schema(description = "주문 생성 요청. 현재 장바구니에 담긴 상품 전체가 주문되고 장바구니는 비워집니다. "
        + "pickupStoreId를 보내면 매장 픽업(PICKUP), 안 보내면 배송(DELIVERY) 주문이 됩니다")
public class OrderRequest {

    @Schema(description = "배송 주소 (배송 주문일 때)", example = "가상시 예시로 1")
    private String deliveryAddress;

    @Schema(description = "배송 우편번호 (배송 주문일 때)", example = "00000")
    private String deliveryZipcode;

    @Schema(description = "수령인 연락처", example = "010-0000-0000")
    private String deliveryPhone;

    @Schema(description = "매장 픽업 매장 ID (픽업 주문일 때만). 없으면 null", example = "1", nullable = true)
    private Long pickupStoreId;
}
