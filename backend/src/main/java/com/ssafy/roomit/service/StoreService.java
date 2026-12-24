package com.ssafy.roomit.service;

import com.ssafy.roomit.common.PageResponse;
import com.ssafy.roomit.common.StockPolicy;
import com.ssafy.roomit.dto.response.StoreResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.util.Comparator;
import java.util.List;
import java.util.NoSuchElementException;

/**
 * 가까운 매장 조회(F16). 매장 수가 적어서 전체를 읽어 자바에서 거리를 계산합니다.
 * 테이블/컬럼은 엔티티 검증(ddl-auto: validate)과 무관하게 JdbcTemplate SQL로 직접 읽습니다.
 */
@Service
@RequiredArgsConstructor
public class StoreService {

    private static final double EARTH_RADIUS_KM = 6371.0088;

    private final JdbcTemplate jdbc;

    /**
     * @param lat, lng   사용자 위치 (둘 다 있으면 가까운 순으로 정렬하고 거리를 계산)
     * @param radiusKm   이 거리 안의 매장만 (null이면 제한 없음)
     * @param productId  지정하면 그 상품을 전시하는 매장만, 매장별 재고와 함께
     * @param page, size 페이징 (page는 1부터, size는 1~100)
     */
    public PageResponse<StoreResponse> findStores(Double lat, Double lng, Double radiusKm, Long productId, int page, int size) {
        if ((lat == null) != (lng == null)) {
            throw new IllegalArgumentException("lat과 lng는 함께 보내야 합니다");
        }
        if (lat != null && (lat < -90 || lat > 90 || lng < -180 || lng > 180)) {
            throw new IllegalArgumentException("위도는 -90~90, 경도는 -180~180 범위여야 합니다");
        }
        if (radiusKm != null && radiusKm <= 0) {
            throw new IllegalArgumentException("radiusKm는 0보다 커야 합니다");
        }
        if (radiusKm != null && lat == null) {
            throw new IllegalArgumentException("radiusKm를 쓰려면 lat, lng도 보내야 합니다");
        }

        List<StoreResponse> stores = productId == null ? loadStores(lat, lng) : loadStoresWithStock(productId, lat, lng);

        // 반경 필터와 정렬은 반올림하지 않은 거리로 합니다. (distanceKm은 표시용으로 소수 1자리)
        if (radiusKm != null) {
            stores = stores.stream().filter(s -> exactDistanceKm(s, lat, lng) <= radiusKm).toList();
        }
        if (lat != null) {
            stores = stores.stream().sorted(Comparator.comparingDouble(s -> exactDistanceKm(s, lat, lng))).toList();
        }
        return PageResponse.of(stores, page, size);
    }

    /** 매장 상세. productId를 주면 그 상품의 이 매장 재고도 같이 돌려줍니다. */
    public StoreResponse getStore(Long storeId, Double lat, Double lng, Long productId) {
        if ((lat == null) != (lng == null)) {
            throw new IllegalArgumentException("lat과 lng는 함께 보내야 합니다");
        }
        List<StoreResponse> all = productId == null ? loadStores(lat, lng) : loadStoresWithStock(productId, lat, lng);
        return all.stream().filter(s -> s.getStoreId().equals(storeId)).findFirst()
                .orElseThrow(() -> new NoSuchElementException(
                        productId == null ? "매장을 찾을 수 없습니다: " + storeId
                                : "매장이 없거나 이 매장에서 취급하지 않는 상품입니다: " + storeId));
    }

    private List<StoreResponse> loadStores(Double lat, Double lng) {
        return jdbc.query("SELECT store_id, name, address, latitude, longitude FROM store ORDER BY store_id",
                (rs, i) -> toResponse(rs.getLong(1), rs.getString(2), rs.getString(3),
                        rs.getDouble(4), rs.getDouble(5), lat, lng, null));
    }

    private List<StoreResponse> loadStoresWithStock(Long productId, Double lat, Double lng) {
        Integer exists = jdbc.queryForObject("SELECT COUNT(*) FROM product WHERE product_id = ?", Integer.class, productId);
        if (exists == null || exists == 0) {
            throw new NoSuchElementException("상품을 찾을 수 없습니다: " + productId);
        }
        return jdbc.query("""
                SELECT s.store_id, s.name, s.address, s.latitude, s.longitude, COALESCE(i.quantity, 0)
                FROM store s
                JOIN store_product sp ON sp.store_id = s.store_id AND sp.product_id = ?
                LEFT JOIN inventory i ON i.store_id = s.store_id AND i.product_id = ?
                ORDER BY s.store_id
                """,
                (rs, n) -> toResponse(rs.getLong(1), rs.getString(2), rs.getString(3),
                        rs.getDouble(4), rs.getDouble(5), lat, lng, rs.getInt(6)),
                productId, productId);
    }

    private StoreResponse toResponse(Long id, String name, String address, double storeLat, double storeLng,
                                     Double lat, Double lng, Integer quantity) {
        Double distance = lat == null ? null : round1(haversineKm(lat, lng, storeLat, storeLng));
        return new StoreResponse(id, name, address, storeLat, storeLng, distance,
                quantity, quantity == null ? null : StockPolicy.status(quantity));
    }

    private static double exactDistanceKm(StoreResponse s, double lat, double lng) {
        return haversineKm(lat, lng, s.getLatitude(), s.getLongitude());
    }

    static double haversineKm(double lat1, double lng1, double lat2, double lng2) {
        double dLat = Math.toRadians(lat2 - lat1);
        double dLng = Math.toRadians(lng2 - lng1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2)) * Math.sin(dLng / 2) * Math.sin(dLng / 2);
        return EARTH_RADIUS_KM * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
    }

    private static double round1(double v) {
        return Math.round(v * 10.0) / 10.0;
    }
}
