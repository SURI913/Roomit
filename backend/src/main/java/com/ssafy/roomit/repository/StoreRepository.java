package com.ssafy.roomit.repository;

import com.ssafy.roomit.entity.Store;
import org.springframework.data.jpa.repository.JpaRepository;

public interface StoreRepository extends JpaRepository<Store, Long> {
}
