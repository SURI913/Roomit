-- ============================================================
-- Roomit 샘플 데이터 (시연·API 연동 테스트용)
-- 대상 DB: roomit (Hibernate가 만든 테이블 기준)
-- 실행: 비어 있는 테이블에 한 번만 실행하세요. (다시 실행하려면 맨 아래 초기화 구문 참고)
-- 인코딩: 반드시 --default-character-set=utf8mb4 로 실행
-- ============================================================
use roomit;
SET NAMES utf8mb4;

-- 1. 카테고리
-- INSERT INTO category (category_id, name) VALUES
--  (1, '소파'),
--  (2, '침대'),
--  (3, '책상'),
--  (4, '의자'),
--  (5, '수납장'),
--  (6, '조명');

-- 2. 상품 (가격: 원, 크기: cm, 무게: kg)
--    model_url은 AR용 3D 모델(.glb) 주소가 정해지면 채웁니다.
-- INSERT INTO product
--  (product_id, category_id, name, description, price, image_url, model_asset_url, weight, width, height, depth) VALUES
--  (1, 1, '모던 3인 패브릭 소파', '푹신한 쿠션과 탈부착 커버를 갖춘 3인용 패브릭 소파입니다.', 489000, 'https://placehold.co/600x400?text=Sofa+1', NULL, 42.00, 210.00, 85.00, 92.00),
--  (2, 1, '미니멀 2인 소파', '작은 거실과 원룸에 어울리는 2인용 소파입니다.', 329000, 'https://placehold.co/600x400?text=Sofa+2', NULL, 31.50, 160.00, 80.00, 85.00),
--  (3, 1, '리클라이너 1인 소파', '등받이 각도를 조절할 수 있는 1인용 리클라이너입니다.', 259000, 'https://placehold.co/600x400?text=Sofa+3', NULL, 24.00, 78.00, 98.00, 88.00),

--  (4, 2, '원목 퀸 침대 프레임', '튼튼한 원목 프레임의 퀸 사이즈 침대입니다.', 599000, 'https://placehold.co/600x400?text=Bed+1', NULL, 58.00, 165.00, 95.00, 210.00),
--  (5, 2, '수납형 싱글 침대', '하단 서랍으로 수납공간을 확보한 싱글 침대입니다.', 389000, 'https://placehold.co/600x400?text=Bed+2', NULL, 45.00, 105.00, 85.00, 205.00),
--  (6, 2, '저상형 슈퍼싱글 침대', '낮은 높이로 공간이 넓어 보이는 슈퍼싱글 침대입니다.', 319000, 'https://placehold.co/600x400?text=Bed+3', NULL, 38.00, 125.00, 70.00, 205.00),

--  (7, 3, '높이조절 모션 데스크', '전동으로 높이를 조절하는 1400 사이즈 책상입니다.', 449000, 'https://placehold.co/600x400?text=Desk+1', NULL, 36.00, 140.00, 125.00, 70.00),
--  (8, 3, '심플 원목 책상', '군더더기 없는 디자인의 1200 원목 책상입니다.', 189000, 'https://placehold.co/600x400?text=Desk+2', NULL, 22.00, 120.00, 74.00, 60.00),
--  (9, 3, 'L자형 컴퓨터 책상', '모서리 공간을 활용하는 L자형 책상입니다.', 259000, 'https://placehold.co/600x400?text=Desk+3', NULL, 33.00, 160.00, 74.00, 120.00),

--  (10, 4, '메쉬 사무용 의자', '허리를 받쳐 주는 메쉬 소재 의자입니다.', 169000, 'https://placehold.co/600x400?text=Chair+1', NULL, 13.00, 62.00, 118.00, 62.00),
--  (11, 4, '패브릭 라운지 의자', '포근한 패브릭 소재의 라운지 체어입니다.', 119000, 'https://placehold.co/600x400?text=Chair+2', NULL, 9.50, 70.00, 80.00, 72.00),
--  (12, 4, '원목 식탁 의자', '단단한 원목으로 만든 식탁 의자입니다.', 59000, 'https://placehold.co/600x400?text=Chair+3', NULL, 4.50, 42.00, 82.00, 45.00),

--  (13, 5, '5단 서랍장', '의류 수납에 좋은 5단 서랍장입니다.', 149000, 'https://placehold.co/600x400?text=Drawer+1', NULL, 28.00, 80.00, 110.00, 40.00),
--  (14, 5, '오픈형 책장', '책과 소품을 두기 좋은 5단 오픈형 책장입니다.', 99000, 'https://placehold.co/600x400?text=Shelf+1', NULL, 19.00, 80.00, 180.00, 30.00),
--  (15, 5, '거실 TV 장식장', '55인치 TV까지 올릴 수 있는 낮은 장식장입니다.', 179000, 'https://placehold.co/600x400?text=TV+Stand', NULL, 30.00, 180.00, 45.00, 40.00),

--  (16, 6, '북유럽 플로어 스탠드', '은은한 간접 조명용 플로어 스탠드입니다.', 79000, 'https://placehold.co/600x400?text=Lamp+1', NULL, 4.00, 35.00, 155.00, 35.00),
--  (17, 6, 'LED 무드 테이블 램프', '밝기 조절이 되는 테이블 램프입니다.', 39000, 'https://placehold.co/600x400?text=Lamp+2', NULL, 1.20, 20.00, 35.00, 20.00),
--  (18, 6, '원형 펜던트 조명', '식탁 위에 달기 좋은 원형 펜던트 조명입니다.', 69000, 'https://placehold.co/600x400?text=Lamp+3', NULL, 2.50, 40.00, 120.00, 40.00);

-- 3. 매장 (시연용 샘플 주소)
-- INSERT INTO store (store_id, name, address, latitude, longitude) VALUES
--  (1, '루밋 예시1점', '가상시 예시로 1', 37.1, 127.0),
--  (2, '루밋 예시2점', '가상시 예시로 2', 37.2, 127.0),
--  (3, '루밋 예시3점', '가상시 예시로 3', 37.3, 127.0),
--  (4, '루밋 예시4점', '가상시 예시로 4', 37.4, 127.0);

-- 회원 계정은 앱에서 직접 생성합니다.

-- 샘플 데이터를 지우고 다시 넣고 싶을 때만 아래를 먼저 실행하세요.
-- (주의: 주문·장바구니 등 이 DB의 모든 데이터가 삭제됩니다)
--
-- SET FOREIGN_KEY_CHECKS = 0;
-- TRUNCATE TABLE cart_item; TRUNCATE TABLE cart; TRUNCATE TABLE order_item;
-- TRUNCATE TABLE customer_order; TRUNCATE TABLE product_like; TRUNCATE TABLE recommendation;
-- TRUNCATE TABLE product_image; TRUNCATE TABLE product; TRUNCATE TABLE category;
-- TRUNCATE TABLE store; TRUNCATE TABLE `user`;
-- SET FOREIGN_KEY_CHECKS = 1;
-- ------------------------------------------------------------category
