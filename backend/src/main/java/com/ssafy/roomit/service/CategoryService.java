package com.ssafy.roomit.service;

import com.ssafy.roomit.dto.response.CategoryResponse;
import com.ssafy.roomit.entity.Category;
import com.ssafy.roomit.repository.CategoryRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CategoryService {

    private final CategoryRepository categoryRepository;

    // 전체 카테고리를 트리 구조로 반환 (최상위 = 대분류)
    public List<CategoryResponse> getCategoryTree() {
        List<Category> all = new ArrayList<>(categoryRepository.findAll());
        all.sort(Comparator.comparing(Category::getCategoryId));

        Map<Long, CategoryResponse> nodes = new LinkedHashMap<>();
        for (Category c : all) {
            nodes.put(c.getCategoryId(), new CategoryResponse(c.getCategoryId(), c.getName()));
        }

        List<CategoryResponse> roots = new ArrayList<>();
        for (Category c : all) {
            CategoryResponse node = nodes.get(c.getCategoryId());
            Long parentId = c.getParent() != null ? c.getParent().getCategoryId() : null;
            if (parentId == null || !nodes.containsKey(parentId)) {
                roots.add(node);
            } else {
                nodes.get(parentId).getChildren().add(node);
            }
        }
        return roots;
    }

    // 주어진 카테고리와 그 아래 모든 하위 카테고리의 ID ("전체 보기"용)
    public List<Long> getSelfAndDescendantIds(Long categoryId) {
        List<Category> all = categoryRepository.findAll();
        if (all.stream().noneMatch(c -> c.getCategoryId().equals(categoryId))) {
            throw new NoSuchElementException("카테고리를 찾을 수 없습니다");
        }

        Map<Long, List<Long>> childrenByParent = new HashMap<>();
        for (Category c : all) {
            if (c.getParent() != null) {
                childrenByParent
                        .computeIfAbsent(c.getParent().getCategoryId(), k -> new ArrayList<>())
                        .add(c.getCategoryId());
            }
        }

        List<Long> result = new ArrayList<>();
        Deque<Long> queue = new ArrayDeque<>(List.of(categoryId));
        while (!queue.isEmpty()) {
            Long id = queue.poll();
            result.add(id);
            queue.addAll(childrenByParent.getOrDefault(id, List.of()));
        }
        return result;
    }
}
