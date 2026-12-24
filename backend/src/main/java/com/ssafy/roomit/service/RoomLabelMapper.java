package com.ssafy.roomit.service;

import java.util.*;

/**
 * 온디바이스 EfficientNet-Lite0(ImageNet 1000종) 라벨을 Roomit 카테고리 이름으로 바꿉니다.
 * 이 모델은 "모던/내추럴" 같은 스타일을 직접 분류하지 못하고 물건 이름을 돌려주므로,
 * 방에 이미 있는 가구를 파악하는 용도로 씁니다. 매핑에 없는 라벨은 무시합니다.
 */
public final class RoomLabelMapper {

    private static final Map<String, String> LABEL_TO_CATEGORY = Map.ofEntries(
            Map.entry("studio couch", "소파"),
            Map.entry("quilt", "침대"),
            Map.entry("pillow", "침대"),
            Map.entry("crib", "침대"),
            Map.entry("cradle", "침대"),
            Map.entry("desk", "책상"),
            Map.entry("desktop computer", "책상"),
            Map.entry("monitor", "책상"),
            Map.entry("dining table", "책상"),
            Map.entry("folding chair", "의자"),
            Map.entry("rocking chair", "의자"),
            Map.entry("barber chair", "의자"),
            Map.entry("throne", "의자"),
            Map.entry("bookcase", "수납장"),
            Map.entry("wardrobe", "수납장"),
            Map.entry("chest", "수납장"),
            Map.entry("china cabinet", "수납장"),
            Map.entry("entertainment center", "수납장"),
            Map.entry("file", "수납장"),
            Map.entry("table lamp", "조명"),
            Map.entry("lampshade", "조명"),
            Map.entry("spotlight", "조명")
    );

    private RoomLabelMapper() {}

    /** 사진에서 이미 보이는 가구 카테고리 */
    public static Set<String> existingCategories(List<String> labels) {
        Set<String> result = new LinkedHashSet<>();
        if (labels == null) return result;
        for (String label : labels) {
            if (label == null) continue;
            String c = LABEL_TO_CATEGORY.get(label.trim().toLowerCase(Locale.ROOT));
            if (c != null) result.add(c);
        }
        return result;
    }
}
