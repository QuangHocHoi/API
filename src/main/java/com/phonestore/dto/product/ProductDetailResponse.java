package com.phonestore.dto.product;

import com.phonestore.entity.enums.ProductStatus;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ProductDetailResponse {
    private Long id;
    private String name;
    private Long price;
    private Integer stock;
    private String description;
    private String image;
    private String specs;
    private IdNameSummary category;
    private IdNameSummary brand;
    private ProductStatus status;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class IdNameSummary {
        private Long id;
        private String name;
    }
}
