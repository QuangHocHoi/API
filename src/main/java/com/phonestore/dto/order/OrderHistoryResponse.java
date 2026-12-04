package com.phonestore.dto.order;

import com.phonestore.entity.enums.OrderStatus;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class OrderHistoryResponse {
    private OrderStatus oldStatus;
    private OrderStatus newStatus;
    private LocalDateTime time;
    private String performedBy;
    private String note;
}
