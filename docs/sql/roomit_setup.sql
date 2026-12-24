-- ============================================================
-- Roomit DB 세팅 (ERD v2.3 기준) — DB + 테이블 16개 + 샘플 데이터
--
-- ⚠ 이 파일은 roomit DB의 테이블을 모두 지우고 처음부터 다시 만듭니다.
--   (회원·주문 등 기존 데이터가 모두 사라집니다. 개발·시연용 DB에서만 실행하세요)
--
-- 실행 (명령 프롬프트):
--   mysql -u YOUR_DB_USER -p --default-character-set=utf8mb4 < roomit_setup.sql
-- Workbench: 파일을 열고 번개 버튼
--
-- ============================================================
SET NAMES utf8mb4;


CREATE DATABASE IF NOT EXISTS roomit DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;
USE roomit;

-- 기존 테이블이 있으면 전부 삭제 (외래키 순서 상관없이 지우도록 검사를 잠시 끔)
SET FOREIGN_KEY_CHECKS = 0;
DROP TABLE IF EXISTS review;
DROP TABLE IF EXISTS product_image;
DROP TABLE IF EXISTS recommendation;
DROP TABLE IF EXISTS store_product;
DROP TABLE IF EXISTS device_token;
DROP TABLE IF EXISTS product_like;
DROP TABLE IF EXISTS inventory;
DROP TABLE IF EXISTS order_item;
DROP TABLE IF EXISTS customer_order;
DROP TABLE IF EXISTS cart_item;
DROP TABLE IF EXISTS cart;
DROP TABLE IF EXISTS preference;
DROP TABLE IF EXISTS store;
DROP TABLE IF EXISTS product;
DROP TABLE IF EXISTS category;
DROP TABLE IF EXISTS `user`;
SET FOREIGN_KEY_CHECKS = 1;

-- 1. USER
CREATE TABLE `user` (
    user_id       BIGINT       AUTO_INCREMENT PRIMARY KEY,
    login_id      VARCHAR(50)  NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    name          VARCHAR(50)  NOT NULL,
    email         VARCHAR(100) NOT NULL,
    created_at    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- 2. CATEGORY
CREATE TABLE category (
    category_id BIGINT       AUTO_INCREMENT PRIMARY KEY,
    parent_id   BIGINT       NULL,
    name        VARCHAR(100) NOT NULL,
    FOREIGN KEY (parent_id) REFERENCES category(category_id)
);

-- 3. PRODUCT
CREATE TABLE product (
    product_id      BIGINT        AUTO_INCREMENT PRIMARY KEY,
    category_id     BIGINT        NOT NULL,
    name            VARCHAR(200)  NOT NULL,
    description     TEXT,
    price           BIGINT        NOT NULL DEFAULT 0,
    weight          DECIMAL(10,2) NULL,
    width           DECIMAL(10,2) NULL,
    height          DECIMAL(10,2) NULL,
    depth           DECIMAL(10,2) NULL,
    dimensions      VARCHAR(100),
    color           VARCHAR(50),
    image_url       VARCHAR(500),
    model_asset_url VARCHAR(500),
    ar_supported    BOOLEAN       NOT NULL DEFAULT FALSE,
    FOREIGN KEY (category_id) REFERENCES category(category_id)
);

-- 4. STORE
CREATE TABLE store (
    store_id  BIGINT        AUTO_INCREMENT PRIMARY KEY,
    name      VARCHAR(200)  NOT NULL,
    address   VARCHAR(500)  NOT NULL,
    latitude  DECIMAL(10,7) NOT NULL,
    longitude DECIMAL(10,7) NOT NULL
);

-- 5. PREFERENCE
CREATE TABLE preference (
    preference_id   BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id         BIGINT NOT NULL,
    room_type       VARCHAR(50),
    room_size       VARCHAR(50),
    budget_min      BIGINT DEFAULT 0,
    budget_max      BIGINT DEFAULT 0,
    style_tags      VARCHAR(500),
    furniture_needs VARCHAR(500),
    FOREIGN KEY (user_id) REFERENCES `user`(user_id)
);

-- 6. CART
CREATE TABLE cart (
    cart_id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    FOREIGN KEY (user_id) REFERENCES `user`(user_id)
);

-- 7. CART_ITEM
CREATE TABLE cart_item (
    cart_item_id BIGINT AUTO_INCREMENT PRIMARY KEY,
    cart_id      BIGINT NOT NULL,
    product_id   BIGINT NOT NULL,
    quantity     INT    NOT NULL DEFAULT 1,
    FOREIGN KEY (cart_id)    REFERENCES cart(cart_id),
    FOREIGN KEY (product_id) REFERENCES product(product_id)
);

-- 8. CUSTOMER_ORDER
CREATE TABLE customer_order (
    order_id           BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id            BIGINT NOT NULL,
    status             ENUM('PENDING','PAID','PREPARING','SHIPPING','DELIVERED','CANCELLED') NOT NULL DEFAULT 'PENDING',
    fulfillment_choice ENUM('DELIVERY','PICKUP') NOT NULL DEFAULT 'DELIVERY',
    total_amount       BIGINT       NOT NULL DEFAULT 0,
    delivery_address   VARCHAR(500) NULL,
    delivery_zipcode   VARCHAR(10)  NULL,
    delivery_phone     VARCHAR(20)  NULL,
    pickup_store_id    BIGINT       NULL,
    ordered_at         DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (user_id)         REFERENCES `user`(user_id),
    FOREIGN KEY (pickup_store_id) REFERENCES store(store_id)
);

-- 9. ORDER_ITEM
CREATE TABLE order_item (
    order_item_id BIGINT AUTO_INCREMENT PRIMARY KEY,
    order_id      BIGINT NOT NULL,
    product_id    BIGINT NOT NULL,
    quantity      INT    NOT NULL DEFAULT 1,
    unit_price    BIGINT NOT NULL DEFAULT 0,
    FOREIGN KEY (order_id)   REFERENCES customer_order(order_id),
    FOREIGN KEY (product_id) REFERENCES product(product_id)
);

-- 10. INVENTORY (매장별 재고)
CREATE TABLE inventory (
    store_id           BIGINT   NOT NULL,
    product_id         BIGINT   NOT NULL,
    quantity           INT      NOT NULL DEFAULT 0,
    low_stock_notified BOOLEAN  NOT NULL DEFAULT FALSE,
    updated_at         DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (store_id, product_id),
    FOREIGN KEY (store_id)   REFERENCES store(store_id),
    FOREIGN KEY (product_id) REFERENCES product(product_id)
);

-- 11. PRODUCT_LIKE
CREATE TABLE product_like (
    like_id    BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id    BIGINT NOT NULL,
    product_id BIGINT NOT NULL,
    UNIQUE (user_id, product_id),
    FOREIGN KEY (user_id)    REFERENCES `user`(user_id),
    FOREIGN KEY (product_id) REFERENCES product(product_id)
);

-- 12. DEVICE_TOKEN
CREATE TABLE device_token (
    device_token_id BIGINT       AUTO_INCREMENT PRIMARY KEY,
    user_id         BIGINT       NOT NULL,
    fcm_token       VARCHAR(500) NOT NULL,
    updated_at      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    FOREIGN KEY (user_id) REFERENCES `user`(user_id)
);

-- 13. STORE_PRODUCT (매장 전시 상품)
CREATE TABLE store_product (
    store_id   BIGINT NOT NULL,
    product_id BIGINT NOT NULL,
    PRIMARY KEY (store_id, product_id),
    FOREIGN KEY (store_id)   REFERENCES store(store_id),
    FOREIGN KEY (product_id) REFERENCES product(product_id)
);

-- 14. RECOMMENDATION (생성형 AI 추천 이력)
CREATE TABLE recommendation (
    recommendation_id  BIGINT       AUTO_INCREMENT PRIMARY KEY,
    user_id            BIGINT       NOT NULL,
    room_type          VARCHAR(50),
    style_tags         VARCHAR(500),
    prompt_summary     TEXT,
    result_product_ids VARCHAR(500),
    result_text        TEXT,
    created_at         DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (user_id) REFERENCES `user`(user_id)
);

-- 15. PRODUCT_IMAGE
CREATE TABLE product_image (
    image_id   BIGINT       AUTO_INCREMENT PRIMARY KEY,
    product_id BIGINT       NOT NULL,
    image_url  VARCHAR(500) NOT NULL,
    sort_order INT          NOT NULL DEFAULT 0,
    FOREIGN KEY (product_id) REFERENCES product(product_id)
);

-- 16. REVIEW (상품 후기·별점, 한 사람이 상품마다 1개)
CREATE TABLE review (
    review_id  BIGINT        AUTO_INCREMENT PRIMARY KEY,
    product_id BIGINT        NOT NULL,
    user_id    BIGINT        NOT NULL,
    rating     INT           NOT NULL,
    content    VARCHAR(1000) NOT NULL,
    created_at DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE (product_id, user_id),
    CHECK (rating BETWEEN 1 AND 5),
    FOREIGN KEY (product_id) REFERENCES product(product_id),
    FOREIGN KEY (user_id)    REFERENCES `user`(user_id)
);

-- ============================================================
-- 샘플 데이터
-- ============================================================

-- 카테고리: 대분류(parent_id = NULL) → 중분류 → 소분류 3단계
--   id 규칙: 대분류 1~, 중분류 10~, 소분류 100~
--   상품은 항상 '소분류'에 연결합니다. 화면의 '전체'/'전체 보기'는 상위 카테고리의 하위 상품을 모아 보여주면 됩니다.
INSERT INTO category (category_id, parent_id, name) VALUES
 (1, NULL, '가구'),
 (2, NULL, '조명'),
 (3, NULL, '소품'),
 (10, 1, '수납장'),
 (11, 1, '소파'),
 (12, 1, '테이블'),
 (13, 1, '의자'),
 (14, 1, '침대'),
 (15, 1, '책상'),
 (16, 1, '선반'),
 (17, 2, '스탠드'),
 (18, 2, '천장 조명'),
 (19, 3, '러그'),
 (20, 3, '쿠션'),
 (100, 10, '서랍장'),
 (101, 10, '책장'),
 (102, 10, '협탁'),
 (103, 10, '진열장'),
 (104, 11, '1인 소파'),
 (105, 11, '2인 소파'),
 (106, 11, '3인 소파'),
 (107, 11, '소파베드'),
 (108, 12, '식탁'),
 (109, 12, '거실 테이블'),
 (110, 12, '사이드 테이블'),
 (111, 13, '식탁 의자'),
 (112, 13, '사무용 의자'),
 (113, 13, '라운지 의자'),
 (114, 14, '싱글 침대'),
 (115, 14, '슈퍼싱글 침대'),
 (116, 14, '퀸 침대'),
 (117, 15, '일반 책상'),
 (118, 15, '모션 데스크'),
 (119, 15, 'L자형 책상'),
 (120, 16, '벽 선반'),
 (121, 16, '스탠드 선반'),
 (122, 17, '플로어 스탠드'),
 (123, 17, '테이블 램프'),
 (124, 18, '펜던트 조명'),
 (125, 18, '실링 조명'),
 (126, 19, '원형 러그'),
 (127, 19, '사각 러그'),
 (128, 20, '쿠션'),
 (129, 20, '방석');

-- 상품 (가격: 원 / 무게: kg / 크기: cm, dimensions = 가로x깊이x높이)
-- 이미지는 임시로 모두 같은 이미지 1개를 씁니다.
-- model_asset_url은 AR용 3D 모델(.glb)이 정해지면 채우고 ar_supported를 TRUE로 바꿉니다.
INSERT INTO product
 (product_id, category_id, name, description, price, weight, width, height, depth, dimensions, color, image_url, model_asset_url, ar_supported) VALUES
 (1, 100, '5단 와이드 서랍장', '의류 수납에 좋은 5단 와이드 서랍장입니다.', 149000, 28.00, 80.00, 110.00, 40.00, '80x40x110', '화이트', 'https://placehold.co/600x600?text=Roomit', NULL, FALSE),
 (2, 100, '3단 미니 서랍장', '좁은 공간에 두기 좋은 3단 서랍장입니다.', 69000, 12.00, 45.00, 70.00, 35.00, '45x35x70', '내추럴', 'https://placehold.co/600x600?text=Roomit', NULL, FALSE),
 (3, 101, '5단 오픈 책장', '책과 소품을 두기 좋은 5단 오픈형 책장입니다.', 99000, 19.00, 80.00, 180.00, 30.00, '80x30x180', '월넛', 'https://placehold.co/600x600?text=Roomit', NULL, FALSE),
 (4, 102, '원목 2단 협탁', '침대 옆에 두기 좋은 서랍형 협탁입니다.', 59000, 7.00, 45.00, 55.00, 40.00, '45x40x55', '내추럴', 'https://placehold.co/600x600?text=Roomit', NULL, FALSE),
 (5, 103, '유리문 진열장', '컬렉션을 보관하는 유리문 진열장입니다.', 219000, 35.00, 80.00, 160.00, 40.00, '80x40x160', '블랙', 'https://placehold.co/600x600?text=Roomit', NULL, FALSE),
 (6, 104, '리클라이너 1인 소파', '등받이 각도를 조절할 수 있는 1인용 리클라이너입니다.', 259000, 24.00, 78.00, 98.00, 88.00, '78x88x98', '브라운', 'https://placehold.co/600x600?text=Roomit', NULL, FALSE),
 (7, 105, '2인용 로우 소파', '작은 거실과 원룸에 어울리는 낮은 2인용 소파입니다.', 319000, 30.00, 160.00, 66.00, 78.00, '160x78x66', '베이지', 'https://placehold.co/600x600?text=Roomit', NULL, FALSE),
 (8, 106, '모던 3인 패브릭 소파', '탈부착 커버를 갖춘 3인용 패브릭 소파입니다.', 489000, 42.00, 210.00, 85.00, 92.00, '210x92x85', '그레이', 'https://placehold.co/600x600?text=Roomit', NULL, FALSE),
 (9, 107, '폴딩 소파베드', '펼치면 침대가 되는 접이식 소파베드입니다.', 279000, 35.00, 190.00, 80.00, 90.00, '190x90x80', '차콜', 'https://placehold.co/600x600?text=Roomit', NULL, FALSE),
 (10, 108, '4인 원목 식탁', '4인 가족에 알맞은 원목 식탁입니다.', 289000, 32.00, 140.00, 75.00, 80.00, '140x80x75', '내추럴', 'https://placehold.co/600x600?text=Roomit', NULL, FALSE),
 (11, 109, '원형 거실 테이블', '소파 앞에 두기 좋은 원형 테이블입니다.', 129000, 14.00, 80.00, 40.00, 80.00, '80x80x40', '화이트', 'https://placehold.co/600x600?text=Roomit', NULL, FALSE),
 (12, 110, '철제 사이드 테이블', '소파 옆에 두는 작은 철제 테이블입니다.', 49000, 4.00, 40.00, 50.00, 40.00, '40x40x50', '블랙', 'https://placehold.co/600x600?text=Roomit', NULL, FALSE),
 (13, 111, '원목 식탁 의자', '단단한 원목으로 만든 식탁 의자입니다.', 59000, 4.50, 42.00, 82.00, 45.00, '42x45x82', '내추럴', 'https://placehold.co/600x600?text=Roomit', NULL, FALSE),
 (14, 112, '메쉬 사무용 의자', '허리를 받쳐 주는 메쉬 소재 의자입니다.', 169000, 13.00, 62.00, 118.00, 62.00, '62x62x118', '블랙', 'https://placehold.co/600x600?text=Roomit', NULL, FALSE),
 (15, 113, '패브릭 라운지 의자', '포근한 패브릭 소재의 라운지 체어입니다.', 119000, 9.50, 70.00, 80.00, 72.00, '70x72x80', '아이보리', 'https://placehold.co/600x600?text=Roomit', NULL, FALSE),
 (16, 114, '수납형 싱글 침대', '하단 서랍으로 수납공간을 확보한 싱글 침대입니다.', 389000, 45.00, 105.00, 85.00, 205.00, '105x205x85', '화이트', 'https://placehold.co/600x600?text=Roomit', NULL, FALSE),
 (17, 115, '저상형 슈퍼싱글 침대', '낮은 높이로 공간이 넓어 보이는 슈퍼싱글 침대입니다.', 319000, 38.00, 125.00, 70.00, 205.00, '125x205x70', '월넛', 'https://placehold.co/600x600?text=Roomit', NULL, FALSE),
 (18, 116, '원목 퀸 침대 프레임', '튼튼한 원목 프레임의 퀸 사이즈 침대입니다.', 599000, 58.00, 165.00, 95.00, 210.00, '165x210x95', '내추럴', 'https://placehold.co/600x600?text=Roomit', NULL, FALSE),
 (19, 117, '심플 원목 책상', '군더더기 없는 디자인의 1200 원목 책상입니다.', 189000, 22.00, 120.00, 74.00, 60.00, '120x60x74', '내추럴', 'https://placehold.co/600x600?text=Roomit', NULL, FALSE),
 (20, 118, '높이조절 모션 데스크', '전동으로 높이를 조절하는 1400 사이즈 책상입니다.', 449000, 36.00, 140.00, 125.00, 70.00, '140x70x125', '화이트', 'https://placehold.co/600x600?text=Roomit', NULL, FALSE),
 (21, 119, 'L자형 컴퓨터 책상', '모서리 공간을 활용하는 L자형 책상입니다.', 259000, 33.00, 160.00, 74.00, 120.00, '160x120x74', '블랙', 'https://placehold.co/600x600?text=Roomit', NULL, FALSE),
 (22, 120, '3단 벽걸이 선반', '벽에 고정하는 3단 선반입니다.', 39000, 3.00, 60.00, 60.00, 20.00, '60x20x60', '화이트', 'https://placehold.co/600x600?text=Roomit', NULL, FALSE),
 (23, 121, '4단 스탠드 선반', '바닥에 세우는 4단 철제 선반입니다.', 79000, 9.00, 60.00, 150.00, 35.00, '60x35x150', '블랙', 'https://placehold.co/600x600?text=Roomit', NULL, FALSE),
 (24, 122, '북유럽 플로어 스탠드', '은은한 간접 조명용 플로어 스탠드입니다.', 79000, 4.00, 35.00, 155.00, 35.00, '35x35x155', '화이트', 'https://placehold.co/600x600?text=Roomit', NULL, FALSE),
 (25, 123, 'LED 무드 테이블 램프', '밝기 조절이 되는 테이블 램프입니다.', 39000, 1.20, 15.00, 48.00, 15.00, '15x15x48', '화이트', 'https://placehold.co/600x600?text=Roomit', 'models/led_mood_table_lamp.glb', TRUE),
 (26, 124, '원형 펜던트 조명', '식탁 위에 달기 좋은 원형 펜던트 조명입니다.', 69000, 2.50, 40.00, 120.00, 40.00, '40x40x120', '블랙', 'https://placehold.co/600x600?text=Roomit', NULL, FALSE),
 (27, 125, 'LED 사각 실링 조명', '방 전체를 밝히는 사각 LED 천장 조명입니다.', 89000, 3.00, 50.00, 10.00, 50.00, '50x50x10', '화이트', 'https://placehold.co/600x600?text=Roomit', NULL, FALSE),
 (28, 126, '원형 극세사 러그', '부드러운 극세사 원형 러그입니다.', 49000, 2.00, 120.00, 1.00, 120.00, '120x120x1', '아이보리', 'https://placehold.co/600x600?text=Roomit', NULL, FALSE),
 (29, 127, '사각 패턴 러그', '거실에 깔기 좋은 사각 패턴 러그입니다.', 89000, 4.00, 200.00, 1.00, 140.00, '200x140x1', '그레이', 'https://placehold.co/600x600?text=Roomit', NULL, FALSE),
 (30, 128, '벨벳 등쿠션', '소파나 침대에 기대기 좋은 벨벳 쿠션입니다.', 19000, 0.50, 45.00, 45.00, 15.00, '45x15x45', '그린', 'https://placehold.co/600x600?text=Roomit', NULL, FALSE),
 (31, 129, '원형 좌식 방석', '바닥에 앉을 때 쓰는 두툼한 방석입니다.', 15000, 0.60, 45.00, 8.00, 45.00, '45x45x8', '베이지', 'https://placehold.co/600x600?text=Roomit', NULL, FALSE),
 (32, 113, '미드센추리 라운지 의자', '우드 셸과 브라운 쿠션이 어우러진 라운지 의자입니다. AR로 배치해 볼 수 있습니다.', 119000, NULL, 81.00, 94.00, 95.00, '81x95x94', '브라운', '/images/products/32.png', 'models/mid_century_lounge_chair.glb', TRUE);

-- 매장 (시연용 샘플)
INSERT INTO store (store_id, name, address, latitude, longitude) VALUES
 (1, '루밋 예시1점', '가상시 예시로 1', 37.1, 127.0),
 (2, '루밋 예시2점', '가상시 예시로 2', 37.2, 127.0),
 (3, '루밋 예시3점', '가상시 예시로 3', 37.3, 127.0),
 (4, '루밋 예시4점', '가상시 예시로 4', 37.4, 127.0);

-- 매장 전시 상품: 모든 매장에 모든 상품 전시
INSERT INTO store_product (store_id, product_id)
SELECT s.store_id, p.product_id FROM store s CROSS JOIN product p;

-- 매장별 재고: 3~12개 사이 (예시2점의 1번 상품은 재고 1개로 '재고 부족' 시연용)
INSERT INTO inventory (store_id, product_id, quantity)
SELECT s.store_id, p.product_id, 3 + ((s.store_id * 7 + p.product_id * 3) % 10)
FROM store s CROSS JOIN product p;
UPDATE inventory SET quantity = 1 WHERE store_id = 2 AND product_id = 1;

-- 회원 계정은 앱에서 직접 생성합니다.
