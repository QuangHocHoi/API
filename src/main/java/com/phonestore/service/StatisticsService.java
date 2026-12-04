package com.phonestore.service;

import com.phonestore.dto.statistics.RevenuePointResponse;
import com.phonestore.dto.statistics.RevenueStatisticsResponse;
import com.phonestore.dto.statistics.TopProductResponse;
import com.phonestore.entity.Order;
import com.phonestore.entity.enums.OrderStatus;
import com.phonestore.exception.BadRequestException;
import com.phonestore.repository.OrderItemRepository;
import com.phonestore.repository.OrderRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

@Service
@RequiredArgsConstructor
public class StatisticsService {

    private static final DateTimeFormatter DAY_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    private static final DateTimeFormatter MONTH_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM");

    private final OrderRepository orderRepository;
    private final OrderItemRepository orderItemRepository;

    @Transactional(readOnly = true)
    public RevenueStatisticsResponse getRevenueStatistics(String type, String from, String to) {
        if (!StringUtils.hasText(type) || !StringUtils.hasText(from) || !StringUtils.hasText(to)) {
            throw new BadRequestException("Vui lòng truyền đầy đủ type, from và to");
        }

        String normalizedType = type.trim().toLowerCase();
        String trimmedFrom = from.trim();
        String trimmedTo = to.trim();

        LocalDateTime start;
        LocalDateTime end;
        DateTimeFormatter groupFormatter;

        if ("day".equals(normalizedType)) {
            LocalDate fromDate;
            LocalDate toDate;
            try {
                fromDate = LocalDate.parse(trimmedFrom, DAY_FORMATTER);
                toDate = LocalDate.parse(trimmedTo, DAY_FORMATTER);
            } catch (DateTimeParseException ex) {
                throw new BadRequestException("Định dạng ngày phải là yyyy-MM-dd");
            }
            if (fromDate.isAfter(toDate)) {
                throw new BadRequestException("Ngày bắt đầu không được lớn hơn ngày kết thúc");
            }
            start = fromDate.atStartOfDay();
            end = toDate.plusDays(1).atStartOfDay();
            groupFormatter = DAY_FORMATTER;
        } else if ("month".equals(normalizedType)) {
            YearMonth fromMonth;
            YearMonth toMonth;
            try {
                fromMonth = YearMonth.parse(trimmedFrom, MONTH_FORMATTER);
                toMonth = YearMonth.parse(trimmedTo, MONTH_FORMATTER);
            } catch (DateTimeParseException ex) {
                throw new BadRequestException("Định dạng tháng phải là yyyy-MM");
            }
            if (fromMonth.isAfter(toMonth)) {
                throw new BadRequestException("Tháng bắt đầu không được lớn hơn tháng kết thúc");
            }
            start = fromMonth.atDay(1).atStartOfDay();
            end = toMonth.plusMonths(1).atDay(1).atStartOfDay();
            groupFormatter = MONTH_FORMATTER;
        } else {
            throw new BadRequestException("Kiểu thống kê không hợp lệ (chỉ nhận 'day' hoặc 'month')");
        }

        List<Order> completedOrders = orderRepository.findOrdersByStatusInRange(OrderStatus.HOAN_THANH, start, end);

        Map<String, long[]> grouped = new TreeMap<>();
        long totalRevenue = 0L;
        for (Order order : completedOrders) {
            String label = order.getOrderDate().format(groupFormatter);
            long[] acc = grouped.computeIfAbsent(label, k -> new long[2]);
            acc[0] += order.getTotalAmount();
            acc[1] += 1;
            totalRevenue += order.getTotalAmount();
        }

        List<RevenuePointResponse> data = grouped.entrySet().stream()
                .map(e -> new RevenuePointResponse(e.getKey(), e.getValue()[0], e.getValue()[1]))
                .toList();

        List<TopProductResponse> topProducts = orderItemRepository.findTopProductsInRange(
                OrderStatus.HOAN_THANH,
                start,
                end,
                PageRequest.of(0, 10)
        );

        return new RevenueStatisticsResponse(
                normalizedType,
                trimmedFrom,
                trimmedTo,
                totalRevenue,
                (long) completedOrders.size(),
                data,
                topProducts
        );
    }
}
