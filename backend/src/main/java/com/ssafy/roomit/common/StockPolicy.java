package com.ssafy.roomit.common;

/**
 * 재고 상태 기준. 수량이 이 값 이하이면 "재고 부족"으로 보고, 관심상품 알림(F17)도 같은 기준을 씁니다.
 * 시연 데이터는 대부분 3개 이상이고 예시2점 1번 상품만 1개라서, 기준을 2로 두면 그 상품만 부족으로 나옵니다.
 */
public final class StockPolicy {
    public static final int LOW_STOCK_THRESHOLD = 2;

    private StockPolicy() {}

    /** OUT_OF_STOCK / LOW_STOCK / IN_STOCK */
    public static String status(int quantity) {
        if (quantity <= 0) return "OUT_OF_STOCK";
        if (quantity <= LOW_STOCK_THRESHOLD) return "LOW_STOCK";
        return "IN_STOCK";
    }
}
