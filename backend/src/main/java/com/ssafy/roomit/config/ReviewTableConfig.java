package com.ssafy.roomit.config;

import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;

/**
 * 서버를 켤 때 review 테이블이 없으면 만듭니다. 이미 있으면 아무것도 바꾸지 않습니다.
 * 상품 목록도 이 테이블을 읽으므로, SQL을 따로 실행하지 않은 PC에서도 목록이 깨지지 않게 하기 위한 것입니다.
 * 테이블 구조를 바꿀 때는 docs/roomit_setup.sql 도 함께 고치세요.
 */
@Configuration
public class ReviewTableConfig {

    @Bean
    ApplicationRunner createReviewTable(JdbcTemplate jdbc) {
        return args -> jdbc.execute("""
                CREATE TABLE IF NOT EXISTS review (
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
                )
                """);
    }
}
