package com.ssafy.roomit.service;

import com.ssafy.roomit.common.ForbiddenException;
import com.ssafy.roomit.common.PageResponse;
import com.ssafy.roomit.dto.request.ReviewRequest;
import com.ssafy.roomit.dto.response.ReviewResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;

/** 상품 후기·별점. review 테이블을 JdbcTemplate SQL로 읽고 씁니다. 한 사람이 상품마다 후기 1개를 쓸 수 있습니다. */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ReviewService {

    /** sort=필드,방향 에서 허용하는 필드 → SQL 컬럼 */
    private static final Map<String, String> SORT_COLUMNS = Map.of(
            "createdAt", "r.created_at",
            "rating", "r.rating");

    private static final String SELECT = """
            SELECT r.review_id, r.product_id, r.user_id, u.name, r.rating, r.content, r.created_at, r.updated_at
            FROM review r
            JOIN `user` u ON u.user_id = r.user_id
            """;

    private static final RowMapper<ReviewResponse> ROW = (rs, i) -> new ReviewResponse(
            rs.getLong(1), rs.getLong(2), rs.getLong(3), rs.getString(4), rs.getInt(5), rs.getString(6),
            rs.getObject(7, LocalDateTime.class), rs.getObject(8, LocalDateTime.class));

    private final JdbcTemplate jdbc;

    /** 상품 하나의 후기 개수와 평균 별점(소수 첫째 자리). 후기가 없으면 0개, 0.0 */
    public record RatingSummary(int reviewCount, double averageRating) {
        public static final RatingSummary NONE = new RatingSummary(0, 0.0);
    }

    public PageResponse<ReviewResponse> getReviews(Long productId, int page, int size, String sort) {
        requireProduct(productId);
        List<ReviewResponse> all = jdbc.query(SELECT + " WHERE r.product_id = ? ORDER BY " + orderBy(sort), ROW, productId);
        return PageResponse.of(all, page, size);
    }

    @Transactional
    public ReviewResponse addReview(Long userId, Long productId, ReviewRequest request) {
        requireProduct(productId);
        try {
            jdbc.update("INSERT INTO review (product_id, user_id, rating, content) VALUES (?, ?, ?, ?)",
                    productId, userId, request.getRating(), request.getContent().trim());
        } catch (DuplicateKeyException e) {
            throw new IllegalArgumentException("이미 후기를 쓴 상품입니다. 기존 후기를 수정해 주세요");
        }
        return jdbc.queryForObject(SELECT + " WHERE r.product_id = ? AND r.user_id = ?", ROW, productId, userId);
    }

    @Transactional
    public ReviewResponse updateReview(Long userId, Long productId, Long reviewId, ReviewRequest request) {
        requireAuthor(userId, findReview(productId, reviewId), "수정");
        jdbc.update("UPDATE review SET rating = ?, content = ? WHERE review_id = ?",
                request.getRating(), request.getContent().trim(), reviewId);
        return findReview(productId, reviewId);
    }

    @Transactional
    public void deleteReview(Long userId, Long productId, Long reviewId) {
        requireAuthor(userId, findReview(productId, reviewId), "삭제");
        jdbc.update("DELETE FROM review WHERE review_id = ?", reviewId);
    }

    /** 상품 목록용: 후기가 있는 상품만 들어 있습니다 (없는 상품은 RatingSummary.NONE) */
    public Map<Long, RatingSummary> getRatingSummaries() {
        Map<Long, RatingSummary> result = new HashMap<>();
        jdbc.query("SELECT product_id, COUNT(*), ROUND(AVG(rating), 1) FROM review GROUP BY product_id",
                rs -> { result.put(rs.getLong(1), new RatingSummary(rs.getInt(2), rs.getDouble(3))); });
        return result;
    }

    public RatingSummary getRatingSummary(Long productId) {
        return jdbc.queryForObject("SELECT COUNT(*), COALESCE(ROUND(AVG(rating), 1), 0) FROM review WHERE product_id = ?",
                (rs, i) -> new RatingSummary(rs.getInt(1), rs.getDouble(2)), productId);
    }

    private ReviewResponse findReview(Long productId, Long reviewId) {
        return jdbc.query(SELECT + " WHERE r.review_id = ? AND r.product_id = ?", ROW, reviewId, productId).stream()
                .findFirst()
                .orElseThrow(() -> new NoSuchElementException("후기를 찾을 수 없습니다"));
    }

    private static void requireAuthor(Long userId, ReviewResponse review, String action) {
        if (!review.getUserId().equals(userId)) {
            throw new ForbiddenException("내가 쓴 후기만 " + action + "할 수 있습니다");
        }
    }

    private void requireProduct(Long productId) {
        Integer n = jdbc.queryForObject("SELECT COUNT(*) FROM product WHERE product_id = ?", Integer.class, productId);
        if (n == null || n == 0) throw new NoSuchElementException("상품을 찾을 수 없습니다");
    }

    private static String orderBy(String sort) {
        String[] parts = (sort == null || sort.isBlank() ? "createdAt,desc" : sort.trim()).split(",");
        String column = parts.length == 0 ? null : SORT_COLUMNS.get(parts[0].trim());
        if (column == null) {
            throw new IllegalArgumentException("sort 필드는 createdAt, rating 중 하나여야 합니다");
        }
        String dir = parts.length > 1 ? parts[1].trim().toLowerCase() : "desc";
        if (!dir.equals("asc") && !dir.equals("desc")) {
            throw new IllegalArgumentException("sort 방향은 asc 또는 desc여야 합니다");
        }
        return column + " " + dir + ", r.review_id " + (column.equals("r.created_at") ? dir : "desc");
    }
}
