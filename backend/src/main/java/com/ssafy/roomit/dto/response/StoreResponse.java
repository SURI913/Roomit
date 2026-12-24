package com.ssafy.roomit.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
@Schema(description = "매장 정보 (위치를 보내면 거리, 상품을 지정하면 그 상품의 매장 재고 포함)")
public class StoreResponse {

    @Schema(example = "2") private Long storeId;
    @Schema(example = "루밋 예시2점") private String name;
    @Schema(example = "가상시 예시로 2") private String address;
    @Schema(example = "37.2") private Double latitude;
    @Schema(example = "127.0") private Double longitude;

    @Schema(description = "요청한 위치에서 매장까지 거리(km, 직선거리). 위치를 보내지 않으면 null", example = "0.0")
    private Double distanceKm;

    @Schema(description = "productId를 지정했을 때 그 상품의 매장 재고 수량. 지정하지 않으면 null", example = "1")
    private Integer quantity;

    @Schema(description = "재고 상태: IN_STOCK(충분), LOW_STOCK(부족, 2개 이하), OUT_OF_STOCK(품절). productId를 지정하지 않으면 null",
            example = "LOW_STOCK")
    private String stockStatus;
}
