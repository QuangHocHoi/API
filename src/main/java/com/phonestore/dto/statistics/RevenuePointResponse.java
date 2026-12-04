package com.phonestore.dto.statistics;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class RevenuePointResponse {
    private String label;
    private Long revenue;
    private Long orders;
}
