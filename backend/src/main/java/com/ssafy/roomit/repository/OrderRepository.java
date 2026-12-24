package com.ssafy.roomit.repository;

import com.ssafy.roomit.entity.CustomerOrder;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;

public interface OrderRepository extends JpaRepository<CustomerOrder, Long> {
    List<CustomerOrder> findByUserUserIdAndOrderedAtGreaterThanEqualOrderByOrderedAtDesc(Long userId, LocalDateTime from);
}
