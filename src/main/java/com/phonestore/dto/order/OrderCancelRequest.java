package com.phonestore.dto.order;

import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class OrderCancelRequest {

    @Size(max = 255, message = "Ghi chú tối đa 255 ký tự")
    private String note;
}
