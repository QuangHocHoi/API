package com.phonestore.dto.order;

import com.phonestore.entity.enums.OrderStatus;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CustomerOrderSummaryResponse {
    private Long id;
    private LocalDateTime orderDate;
    private Long totalAmount;
    private OrderStatus status;
}
