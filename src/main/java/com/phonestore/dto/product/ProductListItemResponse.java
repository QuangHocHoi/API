package com.phonestore.dto.product;

import com.phonestore.entity.enums.ProductStatus;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ProductListItemResponse {
    private Long id;
    private String name;
    private Long price;
    private Integer stock;
    private String image;
    private String categoryName;
    private String brandName;
    private ProductStatus status;
}
