package com.phonestore.repository;

import com.phonestore.entity.OrderHistory;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface OrderHistoryRepository extends JpaRepository<OrderHistory, Long> {

    @EntityGraph(attributePaths = {"performedBy"})
    List<OrderHistory> findByOrderIdOrderByTimeAscIdAsc(Long orderId);
}
