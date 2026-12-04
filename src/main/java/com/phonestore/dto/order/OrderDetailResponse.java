package com.phonestore.dto.order;

import com.phonestore.entity.enums.OrderStatus;
import com.phonestore.entity.enums.PaymentMethod;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class OrderDetailResponse {
    private Long id;
    private LocalDateTime orderDate;
    private OrderStatus status;
    private Long totalAmount;
    private String receiverName;
    private String receiverPhone;
    private String shippingAddress;
    private PaymentMethod paymentMethod;
    private String note;
    private List<OrderItemResponse> items;
}
