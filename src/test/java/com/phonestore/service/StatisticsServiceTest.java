package com.phonestore.service;

import com.phonestore.dto.statistics.RevenueStatisticsResponse;
import com.phonestore.dto.statistics.TopProductResponse;
import com.phonestore.entity.Order;
import com.phonestore.entity.enums.OrderStatus;
import com.phonestore.exception.BadRequestException;
import com.phonestore.repository.OrderItemRepository;
import com.phonestore.repository.OrderRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Pageable;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class StatisticsServiceTest {

    @Mock
    private OrderRepository orderRepository;
    @Mock
    private OrderItemRepository orderItemRepository;

    @InjectMocks
    private StatisticsService statisticsService;

    @Test
    void getRevenueStatistics_byDayAggregatesSortedAndTopProducts() {
        Order o1 = new Order();
        o1.setOrderDate(LocalDateTime.of(2026, 11, 1, 9, 0));
        o1.setTotalAmount(20_000_000L);

        Order o2 = new Order();
        o2.setOrderDate(LocalDateTime.of(2026, 11, 1, 15, 0));
        o2.setTotalAmount(15_000_000L);

        Order o3 = new Order();
        o3.setOrderDate(LocalDateTime.of(2026, 11, 3, 12, 0));
        o3.setTotalAmount(10_000_000L);

        when(orderRepository.findOrdersByStatusInRange(eq(OrderStatus.HOAN_THANH), any(), any()))
                .thenReturn(List.of(o1, o2, o3));
        when(orderItemRepository.findTopProductsInRange(eq(OrderStatus.HOAN_THANH), any(), any(), any(Pageable.class)))
                .thenReturn(List.of(new TopProductResponse(1L, "iPhone 15", 3L)));

        RevenueStatisticsResponse res = statisticsService.getRevenueStatistics("day", "2026-11-01", "2026-11-30");

        assertEquals(45_000_000L, res.getTotalRevenue());
        assertEquals(3L, res.getTotalOrders());
        assertEquals(2, res.getData().size());
        assertEquals("2026-11-01", res.getData().get(0).getLabel());
        assertEquals(35_000_000L, res.getData().get(0).getRevenue());
        assertEquals(2L, res.getData().get(0).getOrders());
        assertEquals(1, res.getTopProducts().size());
    }

    @Test
    void getRevenueStatistics_returnsZeroWhenNoCompletedOrders() {
        when(orderRepository.findOrdersByStatusInRange(eq(OrderStatus.HOAN_THANH), any(), any()))
                .thenReturn(Collections.emptyList());
        when(orderItemRepository.findTopProductsInRange(eq(OrderStatus.HOAN_THANH), any(), any(), any(Pageable.class)))
                .thenReturn(Collections.emptyList());

        RevenueStatisticsResponse res = statisticsService.getRevenueStatistics("month", "2026-01", "2026-12");

        assertEquals(0L, res.getTotalRevenue());
        assertEquals(0L, res.getTotalOrders());
        assertTrue(res.getData().isEmpty());
        assertTrue(res.getTopProducts().isEmpty());
    }

    @Test
    void getRevenueStatistics_throwsBadRequestOnInvalidInput() {
        assertThrows(BadRequestException.class,
                () -> statisticsService.getRevenueStatistics("week", "2026-11-01", "2026-11-30"));
        assertThrows(BadRequestException.class,
                () -> statisticsService.getRevenueStatistics("day", "2026-11-10", "2026-11-01"));
        assertThrows(BadRequestException.class,
                () -> statisticsService.getRevenueStatistics("month", "2026-12", "2026-01"));
    }
}
