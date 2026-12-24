-- ============================================
-- Roomit ERD v2.3 — 수정된 DB 스키마
-- 수정일: 2026-12-12
-- v2.3: WISH→PRODUCT_LIKE 변경, PRODUCT에 무게·크기 컬럼 추가
-- ============================================

-- 1. USER
CREATE TABLE `USER` (
    user_id     BIGINT       AUTO_INCREMENT PRIMARY KEY,
    login_id    VARCHAR(50)  NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    name        VARCHAR(50)  NOT NULL,
    email       VARCHAR(100) NOT NULL,
    created_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- 2. CATEGORY
CREATE TABLE CATEGORY (
    category_id BIGINT       AUTO_INCREMENT PRIMARY KEY,
    parent_id   BIGINT       NULL,
    name        VARCHAR(100) NOT NULL,
    FOREIGN KEY (parent_id) REFERENCES CATEGORY(category_id)
);

-- 3. PRODUCT — ✅ image_url 추가
CREATE TABLE PRODUCT (
    product_id    BIGINT        AUTO_INCREMENT PRIMARY KEY,
    category_id   BIGINT        NOT NULL,
    name          VARCHAR(200)  NOT NULL,
    description   TEXT,
    price         BIGINT        NOT NULL DEFAULT 0,        -- 🔧 int → BIGINT
    weight        DECIMAL(10,2) NULL,                        -- 🆕 무게(kg)
    width         DECIMAL(10,2) NULL,                        -- 🆕 가로(cm)
    height        DECIMAL(10,2) NULL,                        -- 🆕 높이(cm)
    depth         DECIMAL(10,2) NULL,                        -- 🆕 깊이(cm)
    dimensions    VARCHAR(100),
    color         VARCHAR(50),
    image_url     VARCHAR(500),                             -- 🆕 상품 대표 이미지
    model_asset_url VARCHAR(500),
    ar_supported  BOOLEAN       NOT NULL DEFAULT FALSE,
    FOREIGN KEY (category_id) REFERENCES CATEGORY(category_id)
);

-- 4. STORE
CREATE TABLE STORE (
    store_id  BIGINT        AUTO_INCREMENT PRIMARY KEY,
    name      VARCHAR(200)  NOT NULL,
    address   VARCHAR(500)  NOT NULL,
    latitude  DECIMAL(10,7) NOT NULL,
    longitude DECIMAL(10,7) NOT NULL
);

-- 5. PREFERENCE
CREATE TABLE PREFERENCE (
    preference_id  BIGINT       AUTO_INCREMENT PRIMARY KEY,
    user_id        BIGINT       NOT NULL,
    room_type      VARCHAR(50),
    room_size      VARCHAR(50),
    budget_min     BIGINT       DEFAULT 0,                  -- 🔧 int → BIGINT
    budget_max     BIGINT       DEFAULT 0,
    style_tags     VARCHAR(500),
    furniture_needs VARCHAR(500),
    FOREIGN KEY (user_id) REFERENCES `USER`(user_id)
);

-- 6. CART
CREATE TABLE CART (
    cart_id  BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id  BIGINT NOT NULL,
    FOREIGN KEY (user_id) REFERENCES `USER`(user_id)
);

-- 7. CART_ITEM
CREATE TABLE CART_ITEM (
    cart_item_id BIGINT AUTO_INCREMENT PRIMARY KEY,
    cart_id      BIGINT NOT NULL,
    product_id   BIGINT NOT NULL,
    quantity     INT    NOT NULL DEFAULT 1,
    FOREIGN KEY (cart_id)    REFERENCES CART(cart_id),
    FOREIGN KEY (product_id) REFERENCES PRODUCT(product_id)
);

-- 8. CUSTOMER_ORDER — ✅ 테이블명 변경(ORDER는 MySQL 예약어) + 배송주소 + 수령매장 + status enum
CREATE TABLE CUSTOMER_ORDER (
    order_id          BIGINT       AUTO_INCREMENT PRIMARY KEY,
    user_id           BIGINT       NOT NULL,
    status            ENUM('PENDING','PAID','PREPARING','SHIPPING','DELIVERED','CANCELLED')
                                   NOT NULL DEFAULT 'PENDING',      -- 🆕 enum 정의
    fulfillment_choice ENUM('DELIVERY','PICKUP')
                                   NOT NULL DEFAULT 'DELIVERY',     -- 🔧 string → enum
    total_amount      BIGINT       NOT NULL DEFAULT 0,              -- 🔧 int → BIGINT
    -- 배송 주문용
    delivery_address  VARCHAR(500) NULL,                            -- 🆕 배송지 주소
    delivery_zipcode  VARCHAR(10)  NULL,                            -- 🆕 우편번호
    delivery_phone    VARCHAR(20)  NULL,                            -- 🆕 수령인 연락처
    -- 매장 픽업용
    pickup_store_id   BIGINT       NULL,                            -- 🆕 수령 매장
    ordered_at        DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (user_id)         REFERENCES `USER`(user_id),
    FOREIGN KEY (pickup_store_id) REFERENCES STORE(store_id)
);

-- 9. ORDER_ITEM
CREATE TABLE ORDER_ITEM (
    order_item_id BIGINT AUTO_INCREMENT PRIMARY KEY,
    order_id      BIGINT NOT NULL,
    product_id    BIGINT NOT NULL,
    quantity      INT    NOT NULL DEFAULT 1,
    unit_price    BIGINT NOT NULL DEFAULT 0,                -- 🔧 int → BIGINT
    FOREIGN KEY (order_id)   REFERENCES CUSTOMER_ORDER(order_id),
    FOREIGN KEY (product_id) REFERENCES PRODUCT(product_id)
);

-- 10. INVENTORY — ✅ 매장별 재고로 변경 (O2O 핵심)
CREATE TABLE INVENTORY (
    store_id           BIGINT   NOT NULL,                   -- 🆕 매장별 재고
    product_id         BIGINT   NOT NULL,
    quantity           INT      NOT NULL DEFAULT 0,
    low_stock_notified BOOLEAN  NOT NULL DEFAULT FALSE,
    updated_at         DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (store_id, product_id),                     -- 🔧 복합 PK
    FOREIGN KEY (store_id)   REFERENCES STORE(store_id),
    FOREIGN KEY (product_id) REFERENCES PRODUCT(product_id)
);

-- 11. PRODUCT_LIKE — ✅ WISH → PRODUCT_LIKE 변경, like_id 단일 PK
CREATE TABLE PRODUCT_LIKE (
    like_id    BIGINT   AUTO_INCREMENT PRIMARY KEY,
    user_id    BIGINT   NOT NULL,
    product_id BIGINT   NOT NULL,
    UNIQUE (user_id, product_id),                           -- 중복 좋아요 방지
    FOREIGN KEY (user_id)    REFERENCES `USER`(user_id),
    FOREIGN KEY (product_id) REFERENCES PRODUCT(product_id)
);

-- 12. DEVICE_TOKEN
CREATE TABLE DEVICE_TOKEN (
    device_token_id BIGINT       AUTO_INCREMENT PRIMARY KEY,
    user_id         BIGINT       NOT NULL,
    fcm_token       VARCHAR(500) NOT NULL,
    updated_at      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    FOREIGN KEY (user_id) REFERENCES `USER`(user_id)
);

-- 13. STORE_PRODUCT (매장 전시 상품)
CREATE TABLE STORE_PRODUCT (
    store_id   BIGINT NOT NULL,
    product_id BIGINT NOT NULL,
    PRIMARY KEY (store_id, product_id),
    FOREIGN KEY (store_id)   REFERENCES STORE(store_id),
    FOREIGN KEY (product_id) REFERENCES PRODUCT(product_id)
);

-- ============================================
-- 🆕 신규 테이블
-- ============================================

-- 14. RECOMMENDATION — 생성형 AI 추천 이력
CREATE TABLE RECOMMENDATION (
    recommendation_id BIGINT       AUTO_INCREMENT PRIMARY KEY,
    user_id           BIGINT       NOT NULL,
    room_type         VARCHAR(50),
    style_tags        VARCHAR(500),
    prompt_summary    TEXT,                                  -- Gemini에 보낸 요약
    result_product_ids VARCHAR(500),                         -- 추천된 상품 ID 목록 (JSON)
    result_text       TEXT,                                  -- Gemini 응답 원문
    created_at        DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (user_id) REFERENCES `USER`(user_id)
);

-- 15. PRODUCT_IMAGE — 상품 다중 이미지 (선택)
-- image_url 하나로 부족하면 이 테이블도 활용
CREATE TABLE PRODUCT_IMAGE (
    image_id   BIGINT       AUTO_INCREMENT PRIMARY KEY,
    product_id BIGINT       NOT NULL,
    image_url  VARCHAR(500) NOT NULL,
    sort_order INT          NOT NULL DEFAULT 0,
    FOREIGN KEY (product_id) REFERENCES PRODUCT(product_id)
);
