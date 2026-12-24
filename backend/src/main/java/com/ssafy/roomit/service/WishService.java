package com.ssafy.roomit.service;

import com.ssafy.roomit.common.PageResponse;
import com.ssafy.roomit.dto.response.WishResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;

/** 관심상품(F17). product_like 테이블을 JdbcTemplate SQL로 읽고 씁니다. */
@Service
@RequiredArgsConstructor
public class WishService {

    /** 팀 규칙 sort=필드,방향 에서 허용하는 필드 → SQL 컬럼 (product_like에 created_at이 없어 등록 순서는 like_id로 판단) */
    private static final Map<String, String> SORT_COLUMNS = Map.of(
            "createdAt", "pl.like_id",
            "price", "p.price",
            "name", "p.name");

    private static final String SELECT = """
            SELECT p.product_id, p.name, c.name, p.price, p.image_url, p.ar_supported
            FROM product_like pl
            JOIN product p ON p.product_id = pl.product_id
            LEFT JOIN category c ON c.category_id = p.category_id
            """;

    private static final RowMapper<WishResponse> ROW = (rs, i) -> new WishResponse(
            rs.getLong(1), rs.getString(2), rs.getString(3), rs.getLong(4), rs.getString(5), rs.getBoolean(6));

    private final JdbcTemplate jdbc;

    public PageResponse<WishResponse> getWishes(Long userId, int page, int size, String sort) {
        List<WishResponse> all = jdbc.query(SELECT + " WHERE pl.user_id = ? ORDER BY " + orderBy(sort), ROW, userId);
        return PageResponse.of(all, page, size);
    }

    /** @return created=true면 새로 등록(201), false면 이미 등록되어 있던 것(200) */
    @Transactional
    public Result addWish(Long userId, Long productId) {
        requireProduct(productId);
        int updated = jdbc.update("""
                INSERT INTO product_like (user_id, product_id)
                SELECT ?, ? FROM DUAL
                WHERE NOT EXISTS (SELECT 1 FROM product_like WHERE user_id = ? AND product_id = ?)
                """, userId, productId, userId, productId);
        WishResponse wish = jdbc.queryForObject(SELECT + " WHERE pl.user_id = ? AND pl.product_id = ?", ROW, userId, productId);
        return new Result(updated > 0, wish);
    }

    @Transactional
    public void removeWish(Long userId, Long productId) {
        int deleted = jdbc.update("DELETE FROM product_like WHERE user_id = ? AND product_id = ?", userId, productId);
        if (deleted == 0) {
            throw new NoSuchElementException("관심상품으로 등록되지 않은 상품입니다: " + productId);
        }
    }

    private void requireProduct(Long productId) {
        Integer n = jdbc.queryForObject("SELECT COUNT(*) FROM product WHERE product_id = ?", Integer.class, productId);
        if (n == null || n == 0) throw new NoSuchElementException("상품을 찾을 수 없습니다: " + productId);
    }

    static String orderBy(String sort) {
        String s = (sort == null || sort.isBlank()) ? "createdAt,desc" : sort.trim();
        String[] parts = s.split(",");
        String column = SORT_COLUMNS.get(parts[0].trim());
        if (column == null) {
            throw new IllegalArgumentException("sort 필드는 createdAt, price, name 중 하나여야 합니다");
        }
        String dir = parts.length > 1 ? parts[1].trim().toLowerCase() : "desc";
        if (!dir.equals("asc") && !dir.equals("desc")) {
            throw new IllegalArgumentException("sort 방향은 asc 또는 desc여야 합니다");
        }
        return column + " " + dir + ", pl.like_id DESC";
    }

    public record Result(boolean created, WishResponse wish) {}
}
