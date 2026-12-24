package com.ssafy.roomit.common;

import java.util.Comparator;
import java.util.List;
import java.util.Map;

/** 팀 규칙의 정렬 파라미터 "sort=필드,방향" (예: createdAt,desc) 을 목록에 적용합니다. */
public final class SortSpec {

    private SortSpec() {}

    public static <T> List<T> apply(List<T> items, String sort, String defaultSort, Map<String, Comparator<T>> fields) {
        String s = (sort == null || sort.isBlank()) ? defaultSort : sort.trim();
        String[] parts = s.split(",");
        Comparator<T> comparator = fields.get(parts[0].trim());
        if (comparator == null) {
            throw new IllegalArgumentException("sort 필드는 " + String.join(", ", fields.keySet()) + " 중 하나여야 합니다");
        }
        String dir = parts.length > 1 ? parts[1].trim().toLowerCase() : "asc";
        if (!dir.equals("asc") && !dir.equals("desc")) {
            throw new IllegalArgumentException("sort 방향은 asc 또는 desc여야 합니다");
        }
        return items.stream().sorted(dir.equals("desc") ? comparator.reversed() : comparator).toList();
    }

    public static <T, U extends Comparable<? super U>> Comparator<T> by(java.util.function.Function<T, U> key) {
        return Comparator.comparing(key, Comparator.nullsLast(Comparator.naturalOrder()));
    }
}
