package com.phonestore.service;

import com.phonestore.dto.common.MessageResponse;
import com.phonestore.dto.common.PageResponse;
import com.phonestore.dto.product.ProductDetailResponse;
import com.phonestore.dto.product.ProductListItemResponse;
import com.phonestore.dto.product.ProductRequest;
import com.phonestore.entity.Brand;
import com.phonestore.entity.Category;
import com.phonestore.entity.Product;
import com.phonestore.entity.enums.ProductStatus;
import com.phonestore.exception.BadRequestException;
import com.phonestore.exception.ResourceNotFoundException;
import com.phonestore.repository.BrandRepository;
import com.phonestore.repository.CategoryRepository;
import com.phonestore.repository.ProductRepository;
import com.phonestore.repository.ProductSpecification;
import com.phonestore.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
@RequiredArgsConstructor
public class ProductService {

    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;
    private final BrandRepository brandRepository;

    @Transactional(readOnly = true)
    public PageResponse<ProductListItemResponse> getProducts(
            Long categoryId,
            Long brandId,
            Long minPrice,
            Long maxPrice,
            String keyword,
            String statusParam,
            String sortParam,
            int page,
            int size
    ) {
        if (minPrice != null && maxPrice != null && minPrice > maxPrice) {
            throw new BadRequestException("Khoảng giá không hợp lệ (minPrice không được lớn hơn maxPrice)");
        }
        Pageable pageable = buildPageable(page, size, sortParam);
        ProductStatus effectiveStatus = resolveStatusFilter(statusParam);

        Page<ProductListItemResponse> result = productRepository.findAll(
                ProductSpecification.filter(categoryId, brandId, minPrice, maxPrice, effectiveStatus, keyword),
                pageable
        ).map(this::toListItemResponse);

        return PageResponse.from(result);
    }

    @Transactional(readOnly = true)
    public PageResponse<ProductListItemResponse> searchProducts(
            String keyword,
            String statusParam,
            String sortParam,
            int page,
            int size
    ) {
        return getProducts(null, null, null, null, keyword, statusParam, sortParam, page, size);
    }

    @Transactional(readOnly = true)
    public ProductDetailResponse getProductDetail(Long id) {
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy sản phẩm với id = " + id));
        return toDetailResponse(product);
    }

    @Transactional
    public ProductDetailResponse createProduct(ProductRequest request) {
        Category category = categoryRepository.findById(request.getCategoryId())
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy danh mục với id = " + request.getCategoryId()));
        Brand brand = brandRepository.findById(request.getBrandId())
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy thương hiệu với id = " + request.getBrandId()));

        Product product = new Product();
        applyRequestToProduct(product, request, category, brand);
        if (request.getStatus() == null) {
            product.setStatus(ProductStatus.DANG_BAN);
        }
        return toDetailResponse(productRepository.save(product));
    }

    @Transactional
    public ProductDetailResponse updateProduct(Long id, ProductRequest request) {
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy sản phẩm với id = " + id));
        Category category = categoryRepository.findById(request.getCategoryId())
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy danh mục với id = " + request.getCategoryId()));
        Brand brand = brandRepository.findById(request.getBrandId())
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy thương hiệu với id = " + request.getBrandId()));

        applyRequestToProduct(product, request, category, brand);
        return toDetailResponse(productRepository.save(product));
    }

    @Transactional
    public MessageResponse softDeleteProduct(Long id) {
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy sản phẩm với id = " + id));
        product.setStatus(ProductStatus.NGUNG_BAN);
        productRepository.save(product);
        return new MessageResponse("Đã ngừng bán sản phẩm");
    }

    private void applyRequestToProduct(Product product, ProductRequest request, Category category, Brand brand) {
        product.setName(request.getName().trim());
        product.setPrice(request.getPrice());
        product.setStock(request.getStock());
        product.setDescription(request.getDescription());
        product.setImage(request.getImage());
        product.setSpecs(request.getSpecs());
        product.setCategory(category);
        product.setBrand(brand);
        if (request.getStatus() != null) {
            product.setStatus(request.getStatus());
        }
    }

    private ProductStatus resolveStatusFilter(String statusParam) {
        if (!SecurityUtils.isAdmin()) {
            return ProductStatus.DANG_BAN;
        }
        if (statusParam == null) {
            return ProductStatus.DANG_BAN;
        }
        String normalized = statusParam.trim().toUpperCase();
        if (normalized.isEmpty() || "ALL".equals(normalized)) {
            return null;
        }
        try {
            return ProductStatus.valueOf(normalized);
        } catch (IllegalArgumentException ex) {
            throw new BadRequestException("Trạng thái sản phẩm không hợp lệ: " + statusParam);
        }
    }

    private Pageable buildPageable(int page, int size, String sortParam) {
        if (page < 0 || size < 1 || size > 100) {
            throw new BadRequestException("Tham số phân trang không hợp lệ (page >= 0, 1 <= size <= 100)");
        }
        Sort sort = resolveSort(sortParam);
        return PageRequest.of(page, size, sort);
    }

    private Sort resolveSort(String sortParam) {
        if (!StringUtils.hasText(sortParam)) {
            return Sort.by(Sort.Direction.DESC, "createdAt").and(Sort.by(Sort.Direction.DESC, "id"));
        }
        return switch (sortParam.trim()) {
            case "price,asc" -> Sort.by(Sort.Direction.ASC, "price").and(Sort.by(Sort.Direction.ASC, "id"));
            case "price,desc" -> Sort.by(Sort.Direction.DESC, "price").and(Sort.by(Sort.Direction.ASC, "id"));
            case "createdAt,desc" -> Sort.by(Sort.Direction.DESC, "createdAt").and(Sort.by(Sort.Direction.DESC, "id"));
            case "createdAt,asc" -> Sort.by(Sort.Direction.ASC, "createdAt").and(Sort.by(Sort.Direction.ASC, "id"));
            default -> throw new BadRequestException("Kiểu sắp xếp không hợp lệ: " + sortParam);
        };
    }

    private ProductListItemResponse toListItemResponse(Product product) {
        return new ProductListItemResponse(
                product.getId(),
                product.getName(),
                product.getPrice(),
                product.getStock(),
                product.getImage(),
                product.getCategory().getName(),
                product.getBrand().getName(),
                product.getStatus()
        );
    }

    private ProductDetailResponse toDetailResponse(Product product) {
        return new ProductDetailResponse(
                product.getId(),
                product.getName(),
                product.getPrice(),
                product.getStock(),
                product.getDescription(),
                product.getImage(),
                product.getSpecs(),
                new ProductDetailResponse.IdNameSummary(product.getCategory().getId(), product.getCategory().getName()),
                new ProductDetailResponse.IdNameSummary(product.getBrand().getId(), product.getBrand().getName()),
                product.getStatus()
        );
    }
}
