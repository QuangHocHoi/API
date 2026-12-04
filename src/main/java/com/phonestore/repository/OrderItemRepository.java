package com.phonestore.repository;

import com.phonestore.dto.statistics.TopProductResponse;
import com.phonestore.entity.OrderItem;
import com.phonestore.entity.enums.OrderStatus;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface OrderItemRepository extends JpaRepository<OrderItem, Long> {

    @Query("""
            SELECT new com.phonestore.dto.statistics.TopProductResponse(
                oi.product.id,
                oi.product.name,
                SUM(oi.quantity)
            )
            FROM OrderItem oi
            WHERE oi.order.status = :status
              AND oi.order.orderDate >= :start
              AND oi.order.orderDate < :end
            GROUP BY oi.product.id, oi.product.name
            ORDER BY SUM(oi.quantity) DESC, oi.product.id ASC
            """)
    List<TopProductResponse> findTopProductsInRange(
            @Param("status") OrderStatus status,
            @Param("start") LocalDateTime start,
            @Param("end") LocalDateTime end,
            Pageable pageable
    );
}
