package com.ssafy.roomit.repository;

import com.ssafy.roomit.entity.Category;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CategoryRepository extends JpaRepository<Category, Long> {
}
