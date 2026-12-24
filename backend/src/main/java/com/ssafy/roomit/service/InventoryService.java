package com.ssafy.roomit.service;

import com.ssafy.roomit.common.StockPolicy;
import com.ssafy.roomit.dto.response.InventoryResponse;
import com.ssafy.roomit.push.PushSender;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;

/**
 * 매장 재고 변경과 재고 부족 알림(F17).
 * 재고가 임계값(StockPolicy.LOW_STOCK_THRESHOLD, 2개) 이하로 내려가면 그 상품을 관심상품으로 등록한 사용자에게 한 번만 알림을 보내고,
 * inventory.low_stock_notified 로 중복 발송을 막습니다. 재고가 다시 임계값보다 많아지면 표시를 풀어 다음 부족 때 다시 알립니다.
 * 매장 픽업 주문도 같은 규칙으로 재고를 줄입니다.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class InventoryService {

    private final JdbcTemplate jdbc;
    private final PushSender pushSender;

    @Transactional
    public InventoryResponse updateQuantity(Long storeId, Long productId, int quantity) {
        return changeQuantity(storeId, productId, quantity, Runnable::run);
    }

    /**
     * 픽업 주문 수량만큼 매장 재고를 줄입니다. 주문과 같은 트랜잭션이라 주문이 실패하면 재고도 그대로입니다.
     * 재고가 주문 수량보다 적어도 주문은 막지 않고 0으로 만듭니다.
     */
    @Transactional(propagation = Propagation.MANDATORY)
    public void decreaseForPickup(Long storeId, Long productId, int orderedQuantity) {
        // 동시에 들어온 주문이 같은 재고를 읽지 않도록 행을 잠급니다
        List<Integer> current = jdbc.queryForList(
                "SELECT quantity FROM inventory WHERE store_id = ? AND product_id = ? FOR UPDATE",
                Integer.class, storeId, productId);
        if (current.isEmpty()) {
            log.warn("재고 정보가 없어 줄이지 않습니다: store {}, product {}", storeId, productId);
            return;
        }
        int quantity = current.get(0);
        if (quantity < orderedQuantity) {
            log.warn("재고보다 많이 주문됨: store {}, product {}, 재고 {}, 주문 {}", storeId, productId, quantity, orderedQuantity);
        }
        changeQuantity(storeId, productId, Math.max(0, quantity - orderedQuantity), InventoryService::afterCommitAsync);
    }

    /** 주문이 저장된 뒤 다른 스레드에서 보냅니다. FCM이 느려도 주문 응답이 늦어지지 않습니다. */
    private static void afterCommitAsync(Runnable push) {
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                CompletableFuture.runAsync(push);
            }
        });
    }

    private InventoryResponse changeQuantity(Long storeId, Long productId, int quantity, Executor pushExecutor) {
        // 알림을 보냈는지는 잠금을 잡고 읽습니다. 그래야 동시 주문에도 알림이 한 번만 갑니다
        List<Boolean> notified = jdbc.queryForList(
                "SELECT low_stock_notified FROM inventory WHERE store_id = ? AND product_id = ? FOR UPDATE",
                Boolean.class, storeId, productId);
        List<Map<String, Object>> rows = jdbc.queryForList("""
                SELECT s.name AS store_name, p.name AS product_name
                FROM inventory i
                JOIN store s ON s.store_id = i.store_id
                JOIN product p ON p.product_id = i.product_id
                WHERE i.store_id = ? AND i.product_id = ?
                """, storeId, productId);
        if (notified.isEmpty() || rows.isEmpty()) {
            throw new NoSuchElementException("이 매장에 해당 상품의 재고 정보가 없습니다: store " + storeId + ", product " + productId);
        }
        Map<String, Object> row = rows.get(0);
        boolean alreadyNotified = Boolean.TRUE.equals(notified.get(0));

        String status = StockPolicy.status(quantity);
        boolean low = quantity <= StockPolicy.LOW_STOCK_THRESHOLD;
        int notifiedUsers = 0;

        if (low && !alreadyNotified) {
            notifiedUsers = notifyWishers(storeId, productId, quantity,
                    (String) row.get("store_name"), (String) row.get("product_name"), pushExecutor);
        }
        jdbc.update("""
                UPDATE inventory SET quantity = ?, low_stock_notified = ?, updated_at = CURRENT_TIMESTAMP
                WHERE store_id = ? AND product_id = ?
                """, quantity, low, storeId, productId);

        return new InventoryResponse(storeId, productId, quantity, status, notifiedUsers);
    }

    /** @return 알림 대상 사용자 수 (관심상품 등록자 중 FCM 토큰이 있는 사용자) */
    private int notifyWishers(Long storeId, Long productId, int quantity, String storeName, String productName,
                              Executor pushExecutor) {
        List<Map<String, Object>> targets = jdbc.queryForList("""
                SELECT DISTINCT dt.user_id, dt.fcm_token
                FROM product_like pl
                JOIN device_token dt ON dt.user_id = pl.user_id
                WHERE pl.product_id = ?
                """, productId);
        if (targets.isEmpty()) return 0;

        List<String> tokens = targets.stream().map(t -> (String) t.get("fcm_token")).distinct().toList();
        long users = targets.stream().map(t -> t.get("user_id")).distinct().count();
        String body = quantity == 0
                ? storeName + "에서 관심상품 '" + productName + "'이(가) 품절됐어요."
                : storeName + "에 관심상품 '" + productName + "'이(가) " + quantity + "개 남았어요.";
        Map<String, String> data = Map.of(
                "type", quantity == 0 ? "OUT_OF_STOCK" : "LOW_STOCK",
                "storeId", String.valueOf(storeId),
                "productId", String.valueOf(productId),
                "quantity", String.valueOf(quantity));
        pushExecutor.execute(() -> pushSender.send(tokens, "관심상품 재고 알림", body, data));
        return (int) users;
    }
}
