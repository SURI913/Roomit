package com.ssafy.roomit.common;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.List;

/** 목록(페이징) 응답의 data. 팀 규칙: { items, totalCount, page, size }, page는 1부터 */
@Getter
@AllArgsConstructor
@Schema(description = "목록 응답 (페이징)")
public class PageResponse<T> {
    @Schema(description = "이 페이지의 항목") private List<T> items;
    @Schema(description = "전체 개수", example = "42") private int totalCount;
    @Schema(description = "현재 페이지(1부터)", example = "1") private int page;
    @Schema(description = "페이지 크기", example = "20") private int size;

    public static <T> PageResponse<T> of(List<T> all, int page, int size) {
        if (page < 1) throw new IllegalArgumentException("page는 1 이상이어야 합니다");
        if (size < 1 || size > 100) throw new IllegalArgumentException("size는 1~100 사이여야 합니다");
        int from = (int) Math.min((long) (page - 1) * size, all.size());
        int to = Math.min(from + size, all.size());
        return new PageResponse<>(all.subList(from, to), all.size(), page, size);
    }
}
