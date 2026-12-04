package com.phonestore.dto.customer;

import com.phonestore.entity.enums.AccountStatus;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CustomerListItemResponse {
    private Long id;
    private String fullName;
    private String phone;
    private String email;
    private AccountStatus status;
}
