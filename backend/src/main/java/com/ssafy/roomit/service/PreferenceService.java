package com.ssafy.roomit.service;

import com.ssafy.roomit.common.PageResponse;
import com.ssafy.roomit.dto.request.RecommendRequest;
import com.ssafy.roomit.dto.response.PreferenceResponse;
import com.ssafy.roomit.dto.response.RecommendResponse;
import com.ssafy.roomit.dto.response.RecommendationHistoryResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Arrays;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.stream.Collectors;

/**
 * 추천 요청 때 고른 방 분위기(스타일 태그)와 조건을 preference 에, 추천 결과를 recommendation 에 저장합니다.
 * preference 는 회원당 한 줄(마지막 요청으로 갱신), recommendation 은 요청마다 한 줄씩 쌓입니다.
 * 사진은 저장하지 않습니다.
 */
@Service
@RequiredArgsConstructor
public class PreferenceService {

    private final JdbcTemplate jdbc;

    @Transactional
    public void save(Long userId, RecommendRequest req, RecommendResponse res) {
        String styleTags = join(req.getStyleTags());
        String furnitureNeeds = join(req.getFurnitureNeeds());
        long budgetMin = req.getBudgetMin() == null ? 0 : req.getBudgetMin();
        long budgetMax = req.getBudgetMax() == null ? 0 : req.getBudgetMax();

        int updated = jdbc.update("""
                UPDATE preference SET room_type = ?, room_size = ?, budget_min = ?, budget_max = ?,
                       style_tags = ?, furniture_needs = ?
                WHERE user_id = ?
                """, req.getRoomType(), req.getRoomSize(), budgetMin, budgetMax, styleTags, furnitureNeeds, userId);
        if (updated == 0) {
            jdbc.update("""
                    INSERT INTO preference (user_id, room_type, room_size, budget_min, budget_max, style_tags, furniture_needs)
                    VALUES (?, ?, ?, ?, ?, ?, ?)
                    """, userId, req.getRoomType(), req.getRoomSize(), budgetMin, budgetMax, styleTags, furnitureNeeds);
        }

        String productIds = res.getItems().stream()
                .map(i -> String.valueOf(i.getProductId()))
                .collect(Collectors.joining(",", "[", "]"));
        String promptSummary = String.format("방: %s %s / 분위기: %s / 필요한 가구: %s / 예산: %d원~%s / 출처: %s",
                nz(req.getRoomType()), nz(req.getRoomSize()), nz(styleTags), nz(furnitureNeeds),
                budgetMin, budgetMax > 0 ? budgetMax + "원" : "제한 없음", res.getSource());
        jdbc.update("""
                INSERT INTO recommendation (user_id, room_type, style_tags, prompt_summary, result_product_ids, result_text)
                VALUES (?, ?, ?, ?, ?, ?)
                """, userId, req.getRoomType(), styleTags, promptSummary, productIds, res.getSummary());
    }

    public PreferenceResponse getPreference(Long userId) {
        List<PreferenceResponse> rows = jdbc.query("""
                SELECT preference_id, room_type, room_size, budget_min, budget_max, style_tags, furniture_needs
                FROM preference WHERE user_id = ? ORDER BY preference_id DESC LIMIT 1
                """,
                (rs, i) -> new PreferenceResponse(rs.getLong(1), rs.getString(2), rs.getString(3),
                        rs.getLong(4), rs.getLong(5), split(rs.getString(6)), split(rs.getString(7))),
                userId);
        if (rows.isEmpty()) throw new NoSuchElementException("저장된 취향이 없습니다. 먼저 로그인한 상태로 추천을 받아 주세요");
        return rows.get(0);
    }

    public PageResponse<RecommendationHistoryResponse> getHistory(Long userId, int page, int size) {
        List<RecommendationHistoryResponse> all = jdbc.query("""
                SELECT recommendation_id, room_type, style_tags, result_text, result_product_ids, created_at
                FROM recommendation WHERE user_id = ? ORDER BY created_at DESC, recommendation_id DESC
                """,
                (rs, i) -> new RecommendationHistoryResponse(rs.getLong(1), rs.getString(2), split(rs.getString(3)),
                        rs.getString(4), parseIds(rs.getString(5)), rs.getTimestamp(6).toLocalDateTime()),
                userId);
        return PageResponse.of(all, page, size);
    }

    private static String join(List<String> values) {
        if (values == null || values.isEmpty()) return null;
        String s = values.stream().filter(v -> v != null && !v.isBlank()).map(String::trim)
                .collect(Collectors.joining(","));
        if (s.isEmpty()) return null;
        return s.length() > 500 ? s.substring(0, 500) : s;
    }

    private static List<String> split(String value) {
        if (value == null || value.isBlank()) return List.of();
        return Arrays.stream(value.split(",")).map(String::trim).filter(s -> !s.isEmpty()).toList();
    }

    private static List<Long> parseIds(String value) {
        if (value == null) return List.of();
        return Arrays.stream(value.replace("[", "").replace("]", "").split(","))
                .map(String::trim).filter(s -> !s.isEmpty()).map(Long::valueOf).toList();
    }

    private static String nz(String s) {
        return s == null ? "-" : s;
    }
}
