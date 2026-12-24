-- 전용 로컬 테스트 DB에서 회원가입 후 같은 세션에 @demo_login_id를 설정하세요.
-- ============================================================
-- 주문내역 기간 조회(F08) 테스트용 주문 7건
--
-- 날짜는 실행한 날을 기준으로 계산됩니다. 테이블 구조는 바꾸지 않습니다.
--
-- MySQL 세션에서 SET @demo_login_id = 본인의 테스트 로그인 ID(문자열) 설정 후 SOURCE docs/sql/order_period_sample.sql 실행
--
--   months=1: 1건, 2: 2건, 3(기본): 3건, 6: 5건, 12: 6건, 24: 7건
-- ============================================================
SET NAMES utf8mb4;
USE roomit;

SET @old_safe_updates = @@SQL_SAFE_UPDATES;
SET SQL_SAFE_UPDATES = 0;
START TRANSACTION;

SET @uid = (SELECT user_id FROM `user` WHERE login_id = @demo_login_id);
SET @sid = (SELECT MIN(store_id) FROM store);

-- 이전에 이 파일로 넣은 주문 정리
DELETE oi FROM order_item oi JOIN customer_order o ON o.order_id = oi.order_id
 WHERE o.user_id = @uid AND o.delivery_phone = '010-0000-0008';
DELETE FROM customer_order WHERE user_id = @uid AND delivery_phone = '010-0000-0008';

-- 1) 1개월 조회부터 보임
INSERT INTO customer_order (user_id, status, fulfillment_choice, delivery_address, delivery_zipcode, delivery_phone, pickup_store_id, ordered_at)
VALUES (@uid, 'PREPARING', 'DELIVERY', '가상시 예시로 1', '00000', '010-0000-0008', NULL, NOW() - INTERVAL 10 DAY);
SET @oid = LAST_INSERT_ID();
INSERT INTO order_item (order_id, product_id, quantity, unit_price)
SELECT @oid, product_id, CASE product_id WHEN 1 THEN 1 WHEN 4 THEN 2 END, price FROM product WHERE product_id IN (1, 4);

-- 2) 2개월 조회부터 보임
INSERT INTO customer_order (user_id, status, fulfillment_choice, delivery_address, delivery_zipcode, delivery_phone, pickup_store_id, ordered_at)
VALUES (@uid, 'SHIPPING', 'DELIVERY', '가상시 예시로 1', '00000', '010-0000-0008', NULL, NOW() - INTERVAL 1 MONTH - INTERVAL 10 DAY);
SET @oid = LAST_INSERT_ID();
INSERT INTO order_item (order_id, product_id, quantity, unit_price)
SELECT @oid, product_id, 1, price FROM product WHERE product_id IN (7);

-- 3) 3개월(기본) 조회부터 보임
INSERT INTO customer_order (user_id, status, fulfillment_choice, delivery_address, delivery_zipcode, delivery_phone, pickup_store_id, ordered_at)
VALUES (@uid, 'DELIVERED', 'PICKUP', NULL, NULL, '010-0000-0008', @sid, NOW() - INTERVAL 2 MONTH - INTERVAL 10 DAY);
SET @oid = LAST_INSERT_ID();
INSERT INTO order_item (order_id, product_id, quantity, unit_price)
SELECT @oid, product_id, 1, price FROM product WHERE product_id IN (10, 12);

-- 4) 4개월 조회부터 보임 (기본 3개월에는 안 보임)
INSERT INTO customer_order (user_id, status, fulfillment_choice, delivery_address, delivery_zipcode, delivery_phone, pickup_store_id, ordered_at)
VALUES (@uid, 'DELIVERED', 'DELIVERY', '가상시 예시로 1', '00000', '010-0000-0008', NULL, NOW() - INTERVAL 3 MONTH - INTERVAL 10 DAY);
SET @oid = LAST_INSERT_ID();
INSERT INTO order_item (order_id, product_id, quantity, unit_price)
SELECT @oid, product_id, 1, price FROM product WHERE product_id IN (3);

-- 5) 6개월 조회부터 보임
INSERT INTO customer_order (user_id, status, fulfillment_choice, delivery_address, delivery_zipcode, delivery_phone, pickup_store_id, ordered_at)
VALUES (@uid, 'CANCELLED', 'DELIVERY', '가상시 예시로 1', '00000', '010-0000-0008', NULL, NOW() - INTERVAL 5 MONTH - INTERVAL 10 DAY);
SET @oid = LAST_INSERT_ID();
INSERT INTO order_item (order_id, product_id, quantity, unit_price)
SELECT @oid, product_id, 1, price FROM product WHERE product_id IN (15);

-- 6) 9개월 조회부터 보임
INSERT INTO customer_order (user_id, status, fulfillment_choice, delivery_address, delivery_zipcode, delivery_phone, pickup_store_id, ordered_at)
VALUES (@uid, 'DELIVERED', 'PICKUP', NULL, NULL, '010-0000-0008', @sid, NOW() - INTERVAL 8 MONTH - INTERVAL 10 DAY);
SET @oid = LAST_INSERT_ID();
INSERT INTO order_item (order_id, product_id, quantity, unit_price)
SELECT @oid, product_id, CASE product_id WHEN 2 THEN 2 END, price FROM product WHERE product_id IN (2);

-- 7) 15개월 조회부터 보임
INSERT INTO customer_order (user_id, status, fulfillment_choice, delivery_address, delivery_zipcode, delivery_phone, pickup_store_id, ordered_at)
VALUES (@uid, 'DELIVERED', 'DELIVERY', '가상시 예시로 1', '00000', '010-0000-0008', NULL, NOW() - INTERVAL 14 MONTH - INTERVAL 10 DAY);
SET @oid = LAST_INSERT_ID();
INSERT INTO order_item (order_id, product_id, quantity, unit_price)
SELECT @oid, product_id, 1, price FROM product WHERE product_id IN (20, 5);

-- 주문 금액 = 상품 단가 x 수량 합계
UPDATE customer_order o
   SET o.total_amount = (SELECT COALESCE(SUM(oi.unit_price * oi.quantity), 0) FROM order_item oi WHERE oi.order_id = o.order_id)
 WHERE o.user_id = @uid AND o.delivery_phone = '010-0000-0008';

COMMIT;
SET SQL_SAFE_UPDATES = @old_safe_updates;

-- 확인
SELECT o.order_id, o.ordered_at, o.status, o.fulfillment_choice, o.total_amount, COUNT(oi.order_item_id) AS item_count
  FROM customer_order o LEFT JOIN order_item oi ON oi.order_id = o.order_id
 WHERE o.user_id = @uid AND o.delivery_phone = '010-0000-0008'
 GROUP BY o.order_id ORDER BY o.ordered_at DESC;
