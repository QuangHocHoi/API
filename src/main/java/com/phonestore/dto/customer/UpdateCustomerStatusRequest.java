package com.phonestore.dto.customer;

import com.phonestore.entity.enums.AccountStatus;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class UpdateCustomerStatusRequest {

    @NotNull(message = "Trạng thái không được để trống")
    private AccountStatus status;
}
