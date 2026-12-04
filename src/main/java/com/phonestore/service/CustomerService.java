package com.phonestore.service;

import com.phonestore.dto.common.PageResponse;
import com.phonestore.dto.customer.*;
import com.phonestore.entity.Customer;
import com.phonestore.exception.BadRequestException;
import com.phonestore.exception.ResourceNotFoundException;
import com.phonestore.repository.CustomerRepository;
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
public class CustomerService {

    private final CustomerRepository customerRepository;

    @Transactional(readOnly = true)
    public PageResponse<CustomerListItemResponse> getCustomers(String keyword, int page, int size) {
        if (page < 0 || size < 1 || size > 100) {
            throw new BadRequestException("Tham số phân trang không hợp lệ (page >= 0, 1 <= size <= 100)");
        }
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.ASC, "id"));
        String normalizedKeyword = StringUtils.hasText(keyword) ? keyword.trim() : null;

        Page<CustomerListItemResponse> result = customerRepository.searchCustomers(normalizedKeyword, pageable)
                .map(c -> new CustomerListItemResponse(
                        c.getId(),
                        c.getFullName(),
                        c.getPhone(),
                        c.getAccount().getEmail(),
                        c.getAccount().getStatus()
                ));
        return PageResponse.from(result);
    }

    @Transactional(readOnly = true)
    public CustomerDetailResponse getCustomerById(Long id) {
        Customer customer = customerRepository.findWithAccountById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy khách hàng với id = " + id));
        return toDetailResponse(customer);
    }

    @Transactional
    public CustomerDetailResponse updateCustomerByAdmin(Long id, CustomerUpdateRequest request) {
        Customer customer = customerRepository.findWithAccountById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy khách hàng với id = " + id));
        applyUpdate(customer, request);
        return toDetailResponse(customerRepository.save(customer));
    }

    @Transactional
    public CustomerStatusResponse updateCustomerStatus(Long id, UpdateCustomerStatusRequest request) {
        Customer customer = customerRepository.findWithAccountById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy khách hàng với id = " + id));
        customer.getAccount().setStatus(request.getStatus());
        customerRepository.save(customer);
        return new CustomerStatusResponse(customer.getId(), customer.getAccount().getStatus());
    }

    @Transactional(readOnly = true)
    public CustomerDetailResponse getMyProfile() {
        Long accountId = SecurityUtils.getCurrentAccountId();
        Customer customer = customerRepository.findByAccountId(accountId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy hồ sơ khách hàng"));
        return toDetailResponse(customer);
    }

    @Transactional
    public CustomerDetailResponse updateMyProfile(CustomerUpdateRequest request) {
        Long accountId = SecurityUtils.getCurrentAccountId();
        Customer customer = customerRepository.findByAccountId(accountId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy hồ sơ khách hàng"));
        applyUpdate(customer, request);
        return toDetailResponse(customerRepository.save(customer));
    }

    private void applyUpdate(Customer customer, CustomerUpdateRequest request) {
        customer.setFullName(request.getFullName().trim());
        customer.setPhone(request.getPhone().trim());
        customer.setAddress(request.getAddress() != null ? request.getAddress().trim() : null);
    }

    private CustomerDetailResponse toDetailResponse(Customer customer) {
        return new CustomerDetailResponse(
                customer.getId(),
                customer.getAccount().getId(),
                customer.getAccount().getUsername(),
                customer.getAccount().getEmail(),
                customer.getFullName(),
                customer.getPhone(),
                customer.getAddress(),
                customer.getAccount().getStatus()
        );
    }
}
