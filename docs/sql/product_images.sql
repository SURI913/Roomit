-- 상품 이미지 경로 채우기 + 25번 AR 모델 연결 + 32번 AR 상품 추가 (기존 데이터는 지우지 않으며, 여러 번 실행해도 됩니다)
-- 실행: mysql -u YOUR_DB_USER -p --default-character-set=utf8mb4 < product_images.sql
-- 이미지 파일: backend/src/main/resources/static/images/products/{product_id}.png
-- 앱에서는 서버 주소를 앞에 붙여서 불러옵니다. 예) http://서버주소:8080/images/products/1.png
SET NAMES utf8mb4;
USE roomit;

UPDATE product SET image_url = '/images/products/1.png' WHERE product_id = 1; -- 5단 와이드 서랍장
UPDATE product SET image_url = '/images/products/2.png' WHERE product_id = 2; -- 3단 미니 서랍장
UPDATE product SET image_url = '/images/products/3.png' WHERE product_id = 3; -- 5단 오픈 책장
UPDATE product SET image_url = '/images/products/4.png' WHERE product_id = 4; -- 원목 2단 협탁
UPDATE product SET image_url = '/images/products/5.png' WHERE product_id = 5; -- 유리문 진열장
UPDATE product SET image_url = '/images/products/6.png' WHERE product_id = 6; -- 리클라이너 1인 소파
UPDATE product SET image_url = '/images/products/7.png' WHERE product_id = 7; -- 2인용 로우 소파
UPDATE product SET image_url = '/images/products/8.png' WHERE product_id = 8; -- 모던 3인 패브릭 소파
UPDATE product SET image_url = '/images/products/9.png' WHERE product_id = 9; -- 폴딩 소파베드
UPDATE product SET image_url = '/images/products/10.png' WHERE product_id = 10; -- 4인 원목 식탁
UPDATE product SET image_url = '/images/products/11.png' WHERE product_id = 11; -- 원형 거실 테이블
UPDATE product SET image_url = '/images/products/12.png' WHERE product_id = 12; -- 철제 사이드 테이블
UPDATE product SET image_url = '/images/products/13.png' WHERE product_id = 13; -- 원목 식탁 의자
UPDATE product SET image_url = '/images/products/14.png' WHERE product_id = 14; -- 메쉬 사무용 의자
UPDATE product SET image_url = '/images/products/15.png' WHERE product_id = 15; -- 패브릭 라운지 의자
UPDATE product SET image_url = '/images/products/16.png' WHERE product_id = 16; -- 수납형 싱글 침대
UPDATE product SET image_url = '/images/products/17.png' WHERE product_id = 17; -- 저상형 슈퍼싱글 침대
UPDATE product SET image_url = '/images/products/18.png' WHERE product_id = 18; -- 원목 퀸 침대 프레임
UPDATE product SET image_url = '/images/products/19.png' WHERE product_id = 19; -- 심플 원목 책상
UPDATE product SET image_url = '/images/products/20.png' WHERE product_id = 20; -- 높이조절 모션 데스크
UPDATE product SET image_url = '/images/products/21.png' WHERE product_id = 21; -- L자형 컴퓨터 책상
UPDATE product SET image_url = '/images/products/22.png' WHERE product_id = 22; -- 3단 벽걸이 선반
UPDATE product SET image_url = '/images/products/23.png' WHERE product_id = 23; -- 4단 스탠드 선반
UPDATE product SET image_url = '/images/products/24.png' WHERE product_id = 24; -- 북유럽 플로어 스탠드
UPDATE product SET image_url = '/images/products/25.png' WHERE product_id = 25; -- LED 무드 테이블 램프
UPDATE product SET image_url = '/images/products/26.png' WHERE product_id = 26; -- 원형 펜던트 조명
UPDATE product SET image_url = '/images/products/27.png' WHERE product_id = 27; -- LED 사각 실링 조명
UPDATE product SET image_url = '/images/products/28.png' WHERE product_id = 28; -- 원형 극세사 러그
UPDATE product SET image_url = '/images/products/29.png' WHERE product_id = 29; -- 사각 패턴 러그
UPDATE product SET image_url = '/images/products/30.png' WHERE product_id = 30; -- 벨벳 등쿠션
UPDATE product SET image_url = '/images/products/31.png' WHERE product_id = 31; -- 원형 좌식 방석

-- 25번: AR용 3D 모델 연결 (backend/src/main/resources/static/models/led_mood_table_lamp.glb)
UPDATE product SET model_asset_url = 'models/led_mood_table_lamp.glb', ar_supported = TRUE,
    width = 15.00, height = 48.00, depth = 15.00, dimensions = '15x15x48' -- 상품 크기를 모델 크기에 맞춤
WHERE product_id = 25;

-- 32번: AR 테스트 모델(미드센추리 라운지 의자) 상품 추가
INSERT INTO product
 (product_id, category_id, name, description, price, weight, width, height, depth, dimensions, color, image_url, model_asset_url, ar_supported) VALUES
 (32, 113, '미드센추리 라운지 의자', '우드 셸과 브라운 쿠션이 어우러진 라운지 의자입니다. AR로 배치해 볼 수 있습니다.', 119000, NULL, 81.00, 94.00, 95.00, '81x95x94', '브라운', '/images/products/32.png', 'models/mid_century_lounge_chair.glb', TRUE)
ON DUPLICATE KEY UPDATE image_url = VALUES(image_url), model_asset_url = VALUES(model_asset_url), ar_supported = VALUES(ar_supported);

-- 모든 매장에 전시하고 재고 넣기 (이미 있으면 건너뜀)
INSERT IGNORE INTO store_product (store_id, product_id) SELECT store_id, 32 FROM store;
INSERT IGNORE INTO inventory (store_id, product_id, quantity)
SELECT store_id, 32, 3 + ((store_id * 7 + 32 * 3) % 10) FROM store;
