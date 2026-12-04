package com.phonestore.service;

import com.phonestore.dto.brand.BrandRequest;
import com.phonestore.dto.brand.BrandResponse;
import com.phonestore.dto.common.MessageResponse;
import com.phonestore.entity.Brand;
import com.phonestore.exception.ConflictException;
import com.phonestore.exception.ResourceNotFoundException;
import com.phonestore.repository.BrandRepository;
import com.phonestore.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class BrandService {

    private final BrandRepository brandRepository;
    private final ProductRepository productRepository;

    @Transactional(readOnly = true)
    public List<BrandResponse> getAll() {
        return brandRepository.findAll(Sort.by(Sort.Direction.ASC, "id")).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public BrandResponse create(BrandRequest request) {
        String name = request.getName().trim();
        if (brandRepository.existsByNameIgnoreCase(name)) {
            throw new ConflictException("Tên thương hiệu đã tồn tại");
        }
        Brand brand = new Brand();
        brand.setName(name);
        brand.setLogo(request.getLogo());
        return toResponse(brandRepository.save(brand));
    }

    @Transactional
    public BrandResponse update(Long id, BrandRequest request) {
        Brand brand = brandRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy thương hiệu với id = " + id));
        String name = request.getName().trim();
        if (brandRepository.existsByNameIgnoreCaseAndIdNot(name, id)) {
            throw new ConflictException("Tên thương hiệu đã tồn tại");
        }
        brand.setName(name);
        brand.setLogo(request.getLogo());
        return toResponse(brandRepository.save(brand));
    }

    @Transactional
    public MessageResponse delete(Long id) {
        Brand brand = brandRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy thương hiệu với id = " + id));
        if (productRepository.existsByBrandId(id)) {
            throw new ConflictException("Không thể xóa thương hiệu đang có sản phẩm");
        }
        brandRepository.delete(brand);
        return new MessageResponse("Xóa thương hiệu thành công");
    }

    private BrandResponse toResponse(Brand brand) {
        return new BrandResponse(brand.getId(), brand.getName(), brand.getLogo());
    }
}
