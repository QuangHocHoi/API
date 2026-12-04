package com.phonestore.dto.customer;

import com.phonestore.entity.enums.AccountStatus;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CustomerDetailResponse {
    private Long id;
    private Long accountId;
    private String username;
    private String email;
    private String fullName;
    private String phone;
    private String address;
    private AccountStatus status;
}
