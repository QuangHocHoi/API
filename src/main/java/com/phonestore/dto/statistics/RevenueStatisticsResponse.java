package com.phonestore.dto.statistics;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class RevenueStatisticsResponse {
    private String type;
    private String from;
    private String to;
    private Long totalRevenue;
    private Long totalOrders;
    private List<RevenuePointResponse> data;
    private List<TopProductResponse> topProducts;
}
