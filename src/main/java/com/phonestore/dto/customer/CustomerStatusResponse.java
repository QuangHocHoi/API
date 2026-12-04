package com.phonestore.dto.customer;

import com.phonestore.entity.enums.AccountStatus;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CustomerStatusResponse {
    private Long id;
    private AccountStatus status;
}
