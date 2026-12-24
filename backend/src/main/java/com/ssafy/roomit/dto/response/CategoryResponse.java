package com.ssafy.roomit.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.ArrayList;
import java.util.List;

@Getter
@AllArgsConstructor
@Schema(description = "카테고리 (대분류 → 중분류 → 소분류 트리)")
public class CategoryResponse {

    @Schema(description = "카테고리 ID", example = "11")
    private Long id;

    @Schema(description = "카테고리 이름", example = "소파")
    private String name;

    @Schema(description = "하위 카테고리 목록. 소분류는 빈 배열")
    private List<CategoryResponse> children;

    public CategoryResponse(Long id, String name) {
        this(id, name, new ArrayList<>());
    }
}
