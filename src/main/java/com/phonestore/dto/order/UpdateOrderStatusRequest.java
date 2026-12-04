package com.phonestore.dto.order;

import com.phonestore.entity.enums.OrderStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class UpdateOrderStatusRequest {

    @NotNull(message = "Trạng thái mới không được để trống")
    private OrderStatus status;

    @Size(max = 255, message = "Ghi chú tối đa 255 ký tự")
    private String note;
}
