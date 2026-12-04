package com.phonestore.dto.auth;

import com.phonestore.entity.enums.AccountStatus;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class MeResponse {
    private Long accountId;
    private String username;
    private String email;
    private String role;
    private AccountStatus status;
}
