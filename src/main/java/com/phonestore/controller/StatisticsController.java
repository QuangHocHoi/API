package com.phonestore.controller;

import com.phonestore.dto.statistics.RevenueStatisticsResponse;
import com.phonestore.service.StatisticsService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/statistics")
@RequiredArgsConstructor
public class StatisticsController {

    private final StatisticsService statisticsService;

    @GetMapping("/revenue")
    public ResponseEntity<RevenueStatisticsResponse> getRevenue(
            @RequestParam String type,
            @RequestParam String from,
            @RequestParam String to
    ) {
        return ResponseEntity.ok(statisticsService.getRevenueStatistics(type, from, to));
    }
}
